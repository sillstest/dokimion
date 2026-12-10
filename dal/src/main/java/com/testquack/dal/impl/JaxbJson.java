package com.testquack.dal.impl;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.databind.AnnotationIntrospector;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.fasterxml.jackson.databind.introspect.JacksonAnnotationIntrospector;
import com.fasterxml.jackson.databind.type.TypeFactory;
import com.fasterxml.jackson.module.jakarta.xmlbind.JakartaXmlBindAnnotationIntrospector;

/**
 * JSON (un)marshalling that honours the beans' Jakarta XML Binding annotations, then Jackson's.
 *
 * Replaces ru.greatbit.utils.serialize.JsonSerializer (java-utils 2.0), which is configured the same
 * way but reads javax.xml.bind annotations, so it no longer sees the jakarta-annotated beans.
 */
public final class JaxbJson {
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .configure(SerializationFeature.INDENT_OUTPUT, true)
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false)
            .setSerializationInclusion(JsonInclude.Include.NON_NULL)
            .setAnnotationIntrospector(AnnotationIntrospector.pair(
                    new JakartaXmlBindAnnotationIntrospector(TypeFactory.defaultInstance()),
                    new JacksonAnnotationIntrospector()));

    private JaxbJson() {
    }

    public static <T> T unmarshal(String json, Class<T> type) throws Exception {
        return MAPPER.readValue(json, type);
    }

    public static String marshal(Object value) throws Exception {
        return MAPPER.writeValueAsString(value);
    }
}
