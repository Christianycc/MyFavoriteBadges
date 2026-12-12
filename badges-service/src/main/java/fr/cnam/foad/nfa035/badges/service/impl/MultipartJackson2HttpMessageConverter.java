package fr.cnam.foad.nfa035.badges.service.impl;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.AbstractJackson2HttpMessageConverter;
import org.springframework.stereotype.Component;

import java.lang.reflect.Type;

/**
 * Custom Jackson HTTP message converter registered as a Spring @Component to handle
 * mixed multipart/form-data requests (for example, a JSON part alongside a binary file part).
 *
 * Configured for MediaType.APPLICATION_OCTET_STREAM while disabling write support
 * (canWrite(...) always returns false) so it is used only for deserializing incoming
 * request parts rather than serializing outgoing responses.
 *
 * IMPORTANT - NO DIRECT FILE I/O:
 * - This converter operates in memory on HTTP message parts/streams via Jackson's
 *   ObjectMapper and does not directly read or write files on disk.
 */
@Component
public class MultipartJackson2HttpMessageConverter extends AbstractJackson2HttpMessageConverter {

    /**
     * Creates a converter supporting multipart parts sent with Content-Type: application/octet-stream.
     *
     * @param objectMapper Jackson ObjectMapper used to deserialize JSON payloads into Java objects
     */
    public MultipartJackson2HttpMessageConverter(ObjectMapper objectMapper) {
        super(objectMapper, MediaType.APPLICATION_OCTET_STREAM);
    }

    /**
     * Disables writing/serializing responses with this converter.
     *
     * @param clazz     target object class
     * @param mediaType response media type
     * @return always false
     */
    @Override
    public boolean canWrite(Class<?> clazz, MediaType mediaType) {
        return false;
    }

    /**
     * Disables writing/serializing generic types with this converter.
     *
     * @param type      target generic type
     * @param clazz     target object class
     * @param mediaType response media type
     * @return always false
     */
    @Override
    public boolean canWrite(Type type, Class<?> clazz, MediaType mediaType) {
        return false;
    }

    /**
     * Disables writing/serializing responses for any media type with this converter.
     *
     * @param mediaType response media type
     * @return always false
     */
    @Override
    protected boolean canWrite(MediaType mediaType) {
        return false;
    }
}