package com.grupob.banquito.recaudacion.archivo.internal;

import com.grupob.banquito.recaudacion.archivo.ResultadoArchivo;
import com.grupob.banquito.recaudacion.archivo.ResultadoRegistro;
import com.grupob.banquito.recaudacion.archivo.ServicioArchivoRecaudacion;
import com.grupob.banquito.recaudacion.clientes.ServicioPasivos;
import com.grupob.banquito.recaudacion.cobros.ResultadoCobro;
import com.grupob.banquito.recaudacion.cobros.ServicioCobros;
import com.grupob.banquito.recaudacion.cobros.SolicitudCobro;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

@Service
class ServicioArchivoRecaudacionImpl implements ServicioArchivoRecaudacion {

    private final LectorArchivoRecaudacion lector;
    private final ArchivoRecaudacionRepository archivos;
    private final RegistroRecaudacionRepository registros;
    private final NovedadRecaudacionRepository novedades;
    private final EscritorNovedadesRecaudacion escritor;
    private final ServicioCobros cobros;
    private final ServicioPasivos pasivos;
    private final Path carpetaNovedades;

    ServicioArchivoRecaudacionImpl(LectorArchivoRecaudacion lector, ArchivoRecaudacionRepository archivos,
                                   RegistroRecaudacionRepository registros, NovedadRecaudacionRepository novedades,
                                   EscritorNovedadesRecaudacion escritor, ServicioCobros cobros,
                                   ServicioPasivos pasivos,
                                   @Value("${recaudacion.carpeta-novedades}") String carpetaNovedades) {
        this.lector = lector;
        this.archivos = archivos;
        this.registros = registros;
        this.novedades = novedades;
        this.escritor = escritor;
        this.cobros = cobros;
        this.pasivos = pasivos;
        this.carpetaNovedades = Path.of(carpetaNovedades);
    }

    @Override
    public ResultadoArchivo solicitarYProcesar(LocalDate fechaNegocio) {
        String contenido = pasivos.obtenerArchivoRecaudacion(fechaNegocio);
        String encabezado = contenido.lines().filter(linea -> linea.startsWith("H,")).findFirst()
                .orElseThrow(() -> new IllegalStateException("El archivo de recaudación no trae encabezado."));
        String nombre = encabezado.split(",")[1] + ".csv";
        return procesar(nombre, contenido.getBytes(StandardCharsets.UTF_8), fechaNegocio);
    }

    @Override
    public ResultadoArchivo procesar(String nombreArchivo, byte[] contenido, LocalDate fechaNegocio) {
        String nombre = nombreArchivo == null ? "" : nombreArchivo;
        if (nombre.isBlank() || nombre.length() > 30) {
            throw new IllegalArgumentException("El nombre del archivo debe tener entre 1 y 30 caracteres.");
        }
        ArchivoRecaudacionLeido leido;
        try {
            leido = lector.leer(nombre, contenido, fechaNegocio);
        } catch (ArchivoRecaudacionInvalidoException excepcion) {
            return rechazar(nombre, hash(contenido), fechaNegocio, excepcion.codigo());
        }
        if (archivos.existsByNombreArchivoAndHashSha256AndEstadoArchivo(nombre, leido.hashSha256(), "PROCESADO")) {
            return rechazar(nombre, leido.hashSha256(), fechaNegocio, "ARC-006");
        }
        ArchivoRecaudacion archivo;
        try {
            archivo = archivos.saveAndFlush(new ArchivoRecaudacion(nombre, leido.hashSha256(), fechaNegocio,
                    "EN_PROCESO", null));
        } catch (DataIntegrityViolationException excepcion) {
            return rechazar(nombre, leido.hashSha256(), fechaNegocio, "ARC-006");
        }
        List<ResultadoRegistro> resultados = new ArrayList<>();
        for (RegistroRecaudacionLeido registro : leido.registros()) {
            resultados.add(procesarRegistro(archivo.id(), registro, fechaNegocio));
        }
        archivo.procesado();
        archivos.saveAndFlush(archivo);
        ResultadoArchivo resultado = resumen(archivo, resultados);
        novedades.saveAndFlush(new NovedadRecaudacion(archivo.id(), resultado.aceptados(), resultado.rechazados(),
                resultado.duplicados(), resultado.montoTotal()));
        try {
            escritor.escribir(carpetaNovedades.resolve("NOV_" + nombre), resultado, fechaNegocio);
        } catch (IOException excepcion) {
            throw new UncheckedIOException("No se pudo escribir las novedades de recaudación.", excepcion);
        }
        return resultado;
    }

    @Override
    public Page<ResultadoArchivo> listar(Pageable paginacion) {
        return archivos.findAll(paginacion).map(archivo -> {
            var resumen = novedades.findByIdArchivo(archivo.id());
            return new ResultadoArchivo(archivo.id(), archivo.nombreArchivo(), archivo.estadoArchivo(),
                    archivo.codigoError(), resumen.map(NovedadRecaudacion::aceptados).orElse(0),
                    resumen.map(NovedadRecaudacion::rechazados).orElse(0),
                    resumen.map(NovedadRecaudacion::duplicados).orElse(0),
                    resumen.map(NovedadRecaudacion::montoTotal).orElse(BigDecimal.ZERO), List.of());
        });
    }

    @Override
    public Optional<String> novedades(Integer idArchivo) {
        return archivos.findById(idArchivo).flatMap(archivo -> {
            Path ruta = carpetaNovedades.resolve("NOV_" + archivo.nombreArchivo());
            if (!Files.exists(ruta)) {
                return Optional.empty();
            }
            try {
                return Optional.of(Files.readString(ruta, StandardCharsets.UTF_8));
            } catch (IOException excepcion) {
                throw new UncheckedIOException(excepcion);
            }
        });
    }

    private ResultadoRegistro procesarRegistro(Integer idArchivo, RegistroRecaudacionLeido entrada, LocalDate fecha) {
        if (entrada.codigoRechazo() != null) {
            registros.saveAndFlush(new RegistroRecaudacion(idArchivo, entrada, "RECHAZADO", entrada.codigoRechazo()));
            return resultado(entrada, "RECHAZADO", entrada.codigoRechazo(), null);
        }
        if (cobros.existe(entrada.uuidTransaccion())) {
            registros.saveAndFlush(new RegistroRecaudacion(idArchivo, entrada, "DUPLICADO", "REG-002"));
            return resultado(entrada, "DUPLICADO", "REG-002", null);
        }
        RegistroRecaudacion registro = registros.saveAndFlush(new RegistroRecaudacion(idArchivo, entrada, "ACEPTADO", null));
        ResultadoCobro cobro = cobros.registrar(new SolicitudCobro(entrada.uuidTransaccion(), registro.id(),
                entrada.numeroOperacion(), entrada.identificacion(), entrada.monto(), entrada.fechaCobro(),
                entrada.canal(), fecha));
        if (cobro.estado().equals("CONCILIACION")) {
            String codigo = cobro.aplicacion() == null ? "REG-001" : cobro.aplicacion().codigoRechazo();
            registro.rechazar(codigo);
            registros.saveAndFlush(registro);
            return resultado(entrada, "RECHAZADO", codigo, cobro.aplicacion());
        }
        if (cobro.estado().equals("PENDIENTE")) {
            return resultado(entrada, "PENDIENTE", null, null);
        }
        return resultado(entrada, "APLICADO", cobro.aplicacion() == null ? null : cobro.aplicacion().codigoRechazo(),
                cobro.aplicacion());
    }

    private ResultadoRegistro resultado(RegistroRecaudacionLeido entrada, String estado, String codigo,
                                        com.grupob.banquito.recaudacion.clientes.ResultadoAplicacion aplicacion) {
        return new ResultadoRegistro(entrada.posicion(), entrada.uuidTransaccion(), entrada.numeroOperacion(),
                entrada.monto(), estado, codigo, aplicacion);
    }

    private ResultadoArchivo resumen(ArchivoRecaudacion archivo, List<ResultadoRegistro> resultados) {
        int aceptados = 0;
        int rechazados = 0;
        int duplicados = 0;
        BigDecimal total = BigDecimal.ZERO;
        for (ResultadoRegistro registro : resultados) {
            total = total.add(registro.monto() == null ? BigDecimal.ZERO : registro.monto());
            switch (registro.estado()) {
                case "APLICADO", "PENDIENTE" -> aceptados++;
                case "DUPLICADO" -> duplicados++;
                default -> rechazados++;
            }
        }
        return new ResultadoArchivo(archivo.id(), archivo.nombreArchivo(), "PROCESADO", null, aceptados, rechazados,
                duplicados, total, resultados);
    }

    private ResultadoArchivo rechazar(String nombre, String hash, LocalDate fecha, String codigo) {
        ArchivoRecaudacion archivo = archivos.saveAndFlush(new ArchivoRecaudacion(nombre, hash, fecha, "RECHAZADO", codigo));
        ResultadoArchivo resultado = new ResultadoArchivo(archivo.id(), nombre, "RECHAZADO", codigo, 0, 0, 0,
                BigDecimal.ZERO, List.of());
        try {
            escritor.escribir(carpetaNovedades.resolve("NOV_" + nombre), resultado, fecha);
        } catch (IOException excepcion) {
            throw new UncheckedIOException("No se pudo escribir las novedades de recaudación.", excepcion);
        }
        return resultado;
    }

    private String hash(byte[] contenido) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(contenido));
        } catch (NoSuchAlgorithmException excepcion) {
            throw new IllegalStateException("SHA-256 no está disponible.", excepcion);
        }
    }
}
