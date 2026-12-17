package com.grupob.banquito.recaudacion.debito.internal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.grupob.banquito.recaudacion.clientes.CuotaExigible;
import com.grupob.banquito.recaudacion.clientes.ErrorDebitoPasivos;
import com.grupob.banquito.recaudacion.clientes.RespuestaDebitoPasivos;
import com.grupob.banquito.recaudacion.clientes.ServicioCartera;
import com.grupob.banquito.recaudacion.clientes.ServicioParametros;
import com.grupob.banquito.recaudacion.clientes.ServicioPasivos;
import com.grupob.banquito.recaudacion.cobros.ServicioCobros;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class ServicioDebitoPreventivoImplTest {

    private static final LocalDate FECHA = LocalDate.of(2026, 10, 31);

    private ServicioCartera cartera;
    private ServicioPasivos pasivos;
    private ServicioParametros parametros;
    private ServicioCobros cobros;
    private OrdenCobroRepository ordenes;
    private IntentoDebitoRepository intentos;
    private DetalleDebitoRepository detalles;
    private ServicioDebitoPreventivoImpl servicio;
    private OrdenCobro orden;

    @BeforeEach
    void preparar() {
        cartera = mock(ServicioCartera.class);
        pasivos = mock(ServicioPasivos.class);
        parametros = mock(ServicioParametros.class);
        cobros = mock(ServicioCobros.class);
        ordenes = mock(OrdenCobroRepository.class);
        intentos = mock(IntentoDebitoRepository.class);
        detalles = mock(DetalleDebitoRepository.class);
        servicio = new ServicioDebitoPreventivoImpl(cartera, pasivos, parametros, cobros, ordenes, intentos, detalles, 60);
        orden = new OrdenCobro("OP-1", "1712345678", "1002003001", new BigDecimal("500.00"), FECHA, 60);
        when(parametros.valor("PAR-21", FECHA)).thenReturn(new BigDecimal("60"));
        when(cartera.listarCuotasExigibles(FECHA))
                .thenReturn(List.of(new CuotaExigible("OP-1", "1712345678", "1002003001", new BigDecimal("500.00"))));
        when(ordenes.findByNumeroOperacionAndFechaNegocio("OP-1", FECHA)).thenReturn(Optional.empty());
        when(ordenes.saveAndFlush(any(OrdenCobro.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
        when(ordenes.findById(any())).thenReturn(Optional.of(orden));
        when(ordenes.buscar(any(), any(), any())).thenAnswer(invocacion ->
                new org.springframework.data.domain.PageImpl<>(List.of(orden)));
        when(intentos.saveAndFlush(any(IntentoDebito.class))).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    void cobraLaCuotaCompletaConBarridoYLaMarcaComoCompletada() {
        when(pasivos.solicitarDebito(any())).thenReturn(new RespuestaDebitoPasivos(UUID.randomUUID(), "PAGADA",
                new BigDecimal("500.00"), new BigDecimal("500.00"), BigDecimal.ZERO, List.of(
                new RespuestaDebitoPasivos.CobroCuenta("1002003001", new BigDecimal("300.00"), "PRINCIPAL"),
                new RespuestaDebitoPasivos.CobroCuenta("1002003005", new BigDecimal("200.00"), "BARRIDO_SECUNDARIA"))));

        var resumen = servicio.ejecutar(FECHA);

        assertThat(orden.estado()).isEqualTo("COMPLETADA");
        assertThat(orden.siguienteIntentoEn()).isNull();
        assertThat(resumen.completadas()).isEqualTo(1);
        ArgumentCaptor<DetalleDebito> captor = ArgumentCaptor.forClass(DetalleDebito.class);
        verify(detalles, org.mockito.Mockito.times(2)).save(captor.capture());
        assertThat(captor.getAllValues()).extracting(DetalleDebito::tipo).containsExactly("PRINCIPAL", "SECUNDARIA");
    }

    @Test
    void dejaPagoParcialYProgramaElReintentoCuandoNoAlcanzanLosFondos() {
        when(pasivos.solicitarDebito(any())).thenReturn(new RespuestaDebitoPasivos(UUID.randomUUID(), "PARCIAL",
                new BigDecimal("500.00"), new BigDecimal("300.00"), new BigDecimal("200.00"),
                List.of(new RespuestaDebitoPasivos.CobroCuenta("1002003001", new BigDecimal("300.00"), "PRINCIPAL"))));

        servicio.ejecutar(FECHA);

        assertThat(orden.estado()).isEqualTo("PARCIAL");
        assertThat(orden.montoPendiente()).isEqualByComparingTo("200.00");
        assertThat(orden.siguienteIntentoEn()).isAfter(java.time.Instant.now().plusSeconds(59 * 60));
    }

    @Test
    void marcaSinFondosCuandoNoSeCobraNada() {
        when(pasivos.solicitarDebito(any())).thenReturn(new RespuestaDebitoPasivos(UUID.randomUUID(), "SIN_FONDOS",
                new BigDecimal("500.00"), BigDecimal.ZERO, new BigDecimal("500.00"), List.of()));

        servicio.ejecutar(FECHA);

        assertThat(orden.estado()).isEqualTo("SIN_FONDOS");
        verify(cobros, never()).registrar(any());
    }

    @Test
    void siPasivosNoRespondeLaOrdenQuedaEnConciliacionSinReintentoAutomatico() {
        when(pasivos.solicitarDebito(any())).thenThrow(
                new ErrorDebitoPasivos(ErrorDebitoPasivos.Causa.INCIERTO, "sin respuesta", null));

        servicio.ejecutar(FECHA);

        assertThat(orden.estado()).isEqualTo("EN_CONCILIACION");
        assertThat(orden.siguienteIntentoEn()).isNull();
    }

    @Test
    void siPasivosEstabaCaidoSeConservaLaOrdenParaReintentar() {
        when(pasivos.solicitarDebito(any())).thenThrow(
                new ErrorDebitoPasivos(ErrorDebitoPasivos.Causa.NO_ENVIADO, "sin conexión", null));

        servicio.ejecutar(FECHA);

        assertThat(orden.estado()).isEqualTo("PENDIENTE");
        assertThat(orden.siguienteIntentoEn()).isNotNull();
    }

    @Test
    void usaElValorPorDefectoCuandoPar21NoExiste() {
        when(parametros.valor("PAR-21", FECHA)).thenThrow(
                new com.grupob.banquito.recaudacion.clientes.ServicioNoDisponibleException("Parametrización", "sin parámetro"));
        when(pasivos.solicitarDebito(any())).thenReturn(new RespuestaDebitoPasivos(UUID.randomUUID(), "SIN_FONDOS",
                new BigDecimal("500.00"), BigDecimal.ZERO, new BigDecimal("500.00"), List.of()));

        servicio.ejecutar(FECHA);

        assertThat(orden.reintentoIntervaloMin()).isEqualTo(60);
    }
}
