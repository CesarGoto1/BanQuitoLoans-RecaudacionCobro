package com.grupob.banquito.recaudacion.clientes.internal;

import com.grupob.banquito.recaudacion.clientes.ErrorDebitoPasivos;
import com.grupob.banquito.recaudacion.clientes.ErrorDebitoPasivos.Causa;
import com.grupob.banquito.recaudacion.clientes.RespuestaDebitoPasivos;
import com.grupob.banquito.recaudacion.clientes.ServicioNoDisponibleException;
import com.grupob.banquito.recaudacion.clientes.ServicioPasivos;
import com.grupob.banquito.recaudacion.clientes.SolicitudDebitoPasivos;
import java.net.ConnectException;
import java.time.Duration;
import java.time.LocalDate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.ResourceAccessException;

@Service
class ServicioPasivosRest implements ServicioPasivos {

    private final RestClient cliente;

    ServicioPasivosRest(@Value("${recaudacion.pasivos.url}") String url,
                        @Value("${recaudacion.pasivos.plazo-lectura-segundos}") long plazoLectura) {
        SimpleClientHttpRequestFactory fabrica = new SimpleClientHttpRequestFactory();
        fabrica.setConnectTimeout(Duration.ofSeconds(3));
        fabrica.setReadTimeout(Duration.ofSeconds(plazoLectura));
        this.cliente = RestClient.builder().baseUrl(url).requestFactory(fabrica)
                .defaultHeader("X-Identificacion", "recaudacion")
                .defaultHeader("X-Rol", "ANALISTA")
                .build();
    }

    @Override
    public RespuestaDebitoPasivos solicitarDebito(SolicitudDebitoPasivos solicitud) {
        try {
            RespuestaDebitoPasivos respuesta = cliente.post()
                    .uri("/api/v1/pasivos/debitos/solicitar")
                    .header("X-Idempotencia-Key", solicitud.idempotenciaKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(solicitud)
                    .retrieve()
                    .body(RespuestaDebitoPasivos.class);
            if (respuesta == null || respuesta.uuidTransaccion() == null || respuesta.estado() == null) {
                throw new ErrorDebitoPasivos(Causa.INCIERTO, "Pasivos devolvió una respuesta incompleta.", null);
            }
            return respuesta;
        } catch (HttpClientErrorException excepcion) {
            throw new ErrorDebitoPasivos(Causa.RECHAZADO, "Pasivos rechazó el débito: " + excepcion.getStatusCode(), excepcion);
        } catch (ResourceAccessException excepcion) {
            Causa causa = excepcion.getCause() instanceof ConnectException ? Causa.NO_ENVIADO : Causa.INCIERTO;
            throw new ErrorDebitoPasivos(causa, "No hubo respuesta de Pasivos.", excepcion);
        } catch (RestClientException excepcion) {
            throw new ErrorDebitoPasivos(Causa.INCIERTO, "Falló la llamada a Pasivos.", excepcion);
        }
    }

    @Override
    public String obtenerArchivoRecaudacion(LocalDate fechaProceso) {
        try {
            String contenido = cliente.get()
                    .uri("/api/recaudaciones/archivo?fechaProceso={fecha}", fechaProceso)
                    .retrieve()
                    .body(String.class);
            if (contenido == null || contenido.isBlank()) {
                throw new ServicioNoDisponibleException("Pasivos", "el archivo de recaudación llegó vacío");
            }
            return contenido;
        } catch (RestClientException excepcion) {
            throw new ServicioNoDisponibleException("Pasivos", excepcion);
        }
    }
}
