package com.intern.memo.adapter.markdown.testutil;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

public class SpecExampleLoader {

    private static final String BASE_MARKDOWN_RESOURCE_PATH = "/markdown/";

    public static class Example {
        public String markdown;
        public String html;
        public int example;
        public String section;

        @Override
        public String toString() {
            return "Example " + example + ": " + section;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (o == null || getClass() != o.getClass()) return false;
            Example example1 = (Example) o;
            return example == example1.example;
        }

        @Override
        public int hashCode() {
            return Objects.hash(example);
        }
    }
    
    public static Stream<Example> loadExamples(String resourceName) {
        String resourcePath = BASE_MARKDOWN_RESOURCE_PATH + resourceName;
        
        try (InputStream in = SpecExampleLoader.class.getResourceAsStream(resourcePath)) {
            if (in == null) {
                throw new RuntimeException("Failed to load resource: " + resourcePath);
            }
            ObjectMapper mapper = new ObjectMapper();
            List<Example> examples = mapper.readValue(in, new TypeReference<List<Example>>() {});
            return examples.stream();
        } catch (IOException e) {
            throw new RuntimeException("Failed to load examples from " + resourcePath, e);
        }
    }

    public static String loadTextContent(String resourceName) {
        String resourcePath = BASE_MARKDOWN_RESOURCE_PATH + resourceName;
        StringBuilder content = new StringBuilder();

        try (InputStream inputStream = SpecExampleLoader.class.getResourceAsStream(resourcePath);
             BufferedReader reader = new BufferedReader(new InputStreamReader(Objects.requireNonNull(inputStream), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                content.append(line).append(System.lineSeparator());
            }
            return content.toString();
        } catch (IOException e) {
            throw new RuntimeException("Failed to load text content from " + resourcePath, e);
        }
    }
}