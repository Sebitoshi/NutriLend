package com.nutriLens.NutriLens.infrastructure.port.out.persistence.adapter;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;
import com.nutriLens.NutriLens.domain.model.MediaType;
import com.nutriLens.NutriLens.domain.model.NutritionProfile;
import com.nutriLens.NutriLens.domain.port.out.MealAiPort;
import com.nutriLens.NutriLens.infrastructure.config.GeminiConfig;
import com.nutriLens.NutriLens.infrastructure.config.GroqConfig;
import com.nutriLens.NutriLens.infrastructure.port.out.persistence.adapter.gemini.dto.GeminiRequest;
import com.nutriLens.NutriLens.infrastructure.port.out.persistence.adapter.gemini.dto.GeminiResponse;
import com.nutriLens.NutriLens.infrastructure.port.out.persistence.adapter.groq.dto.GroqRequest;
import com.nutriLens.NutriLens.infrastructure.port.out.persistence.adapter.groq.dto.GroqResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.Base64;
import java.util.List;

@Slf4j
@Component
public class MealAiAdapter implements MealAiPort {

    private final RestClient geminiRestClient;
    private final RestClient groqRestClient;
    private final GeminiConfig geminiConfig;
    private final GroqConfig groqConfig;
    private final ObjectMapper objectMapper;

    public MealAiAdapter(
            @Qualifier("geminiRestClient") RestClient geminiRestClient,
            @Qualifier("groqRestClient") RestClient groqRestClient,
            GeminiConfig geminiConfig,
            GroqConfig groqConfig,
            ObjectMapper objectMapper) {
        this.geminiRestClient = geminiRestClient;
        this.groqRestClient = groqRestClient;
        this.geminiConfig = geminiConfig;
        this.groqConfig = groqConfig;
        this.objectMapper = objectMapper;
    }

    @Override
    public NutritionProfile analyze(byte[] fileByte, MediaType type) {
        log.info("=== MealAiAdapter.analyze() recibido: type={}, bytes={} ===", type, fileByte.length);
        try {
            NutritionProfile result = analyzeWithGemini(fileByte, type);
            return result;
        } catch (Exception e) {
            log.warn("Gemini fallo para {}, intentando con Groq: {}", type, e.getClass().getSimpleName());
            try {
                NutritionProfile result = analyzeWithGroq(fileByte, type);
                return result;
            } catch (Exception ex) {
                log.error("Ambos proveedores de IA fallaron para {} ({})", type, ex.getClass().getSimpleName());
                throw new RuntimeException("Error en analisis de IA para " + type, ex);
            }
        }
    }

    @Override
    public NutritionProfile analyzeText(String description) {
        log.info("Iniciando analisis de texto...");
        try {
            return analyzeTextWithGemini(description);
        } catch (Exception e) {
            log.warn("Gemini fallo en analisis de texto, intentando con Groq: {}", e.getClass().getSimpleName());
            try {
                return analyzeTextWithGroq(description);
            } catch (Exception ex) {
                log.error("Ambos proveedores de IA fallaron en analisis de texto ({})", ex.getClass().getSimpleName());
                throw new RuntimeException("Error en analisis de texto IA", ex);
            }
        }
    }

    private NutritionProfile analyzeWithGemini(byte[] fileByte, MediaType type) {
        String apiKey = geminiConfig.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("Gemini API key no configurada, saltando...");
            throw new IllegalStateException("Gemini no configurado");
        }

        log.info("Iniciando analisis con Gemini para {} ({} bytes)...", type, fileByte.length);
        String base64Data = Base64.getEncoder().encodeToString(fileByte);
        String prompt = buildPrompt(type);
        String mimeType;
        if (type == MediaType.IMAGE) {
            mimeType = "image/jpeg";
        } else if (fileByte.length > 4 && fileByte[0] == 0x52 && fileByte[1] == 0x49 && fileByte[2] == 0x46 && fileByte[3] == 0x46) {
            mimeType = "audio/wav";
        } else {
            mimeType = "audio/mp4";
        }

        log.info("Enviando a Gemini: type={}, mimeType={}, promptLength={}, base64Length={}", type, mimeType, prompt.length(), base64Data.length());

        GeminiRequest.Part promptPart = GeminiRequest.Part.text(prompt);
        GeminiRequest.Part mediaPart = GeminiRequest.Part.image(mimeType, base64Data);
        GeminiRequest.Content content = new GeminiRequest.Content("user", List.of(promptPart, mediaPart));
        GeminiRequest.GenerationConfig genConfig = new GeminiRequest.GenerationConfig("application/json");
        GeminiRequest request = new GeminiRequest(
                List.of(content),
                null,
                genConfig);

        log.info("Enviando solicitud a Gemini para {}...", type);
        GeminiResponse response = geminiRestClient.post()
                .uri("/v1beta/models/gemini-2.5-flash-lite:generateContent")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(GeminiResponse.class);

        if (response != null && !response.candidates().isEmpty()) {
            String jsonText = response.candidates().get(0).content().parts().get(0).text();
            return parseNutritionJson(jsonText);
        }

        throw new RuntimeException("Gemini no devolvio sugerencias validas");
    }

    private NutritionProfile analyzeWithGroq(byte[] fileByte, MediaType type) {
        String apiKey = groqConfig.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("Groq API key no configurada, saltando...");
            throw new IllegalStateException("Groq no configurado");
        }

        log.info("Iniciando analisis con Groq...");
        String base64Data = Base64.getEncoder().encodeToString(fileByte);
        String prompt = buildPrompt(type);

        GroqRequest request = GroqRequest.analysis("llama-3.3-70b-versatile",
                prompt + "\n\nDatos del archivo (base64): " + base64Data);

        GroqResponse response = groqRestClient.post()
                .uri("/chat/completions")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(GroqResponse.class);

        if (response != null && !response.choices().isEmpty()) {
            String content = response.choices().get(0).message().content();
            return parseNutritionJson(content);
        }

        throw new RuntimeException("Groq no devolvio sugerencias validas");
    }

    private NutritionProfile analyzeTextWithGemini(String description) {
        String apiKey = geminiConfig.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("Gemini API key no configurada, saltando...");
            throw new IllegalStateException("Gemini no configurado");
        }

        log.info("Iniciando analisis de texto con Gemini...");
        String prompt = buildTextPrompt();

        GeminiRequest.Part promptPart = GeminiRequest.Part.text(prompt);
        GeminiRequest.Part descPart = GeminiRequest.Part.text(description);
        GeminiRequest.Content content = new GeminiRequest.Content("user", List.of(promptPart, descPart));
        GeminiRequest request = new GeminiRequest(
                List.of(content),
                null,
                new GeminiRequest.GenerationConfig("application/json"));

        GeminiResponse response = geminiRestClient.post()
                .uri("/v1beta/models/gemini-2.5-flash-lite:generateContent")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(GeminiResponse.class);

        if (response != null && !response.candidates().isEmpty()) {
            String jsonText = response.candidates().get(0).content().parts().get(0).text();
            return parseNutritionJson(jsonText);
        }

        throw new RuntimeException("Gemini no devolvio sugerencias validas para el texto");
    }

    private NutritionProfile analyzeTextWithGroq(String description) {
        String apiKey = groqConfig.getApiKey();
        if (apiKey == null || apiKey.isBlank()) {
            log.warn("Groq API key no configurada, saltando...");
            throw new IllegalStateException("Groq no configurado");
        }

        log.info("Iniciando analisis de texto con Groq...");
        String prompt = buildTextPrompt();

        GroqRequest request = GroqRequest.analysis("llama-3.3-70b-versatile",
                prompt + "\n\nDescripcion de la comida: " + description);

        GroqResponse response = groqRestClient.post()
                .uri("/chat/completions")
                .contentType(org.springframework.http.MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .body(GroqResponse.class);

        if (response != null && !response.choices().isEmpty()) {
            String content = response.choices().get(0).message().content();
            return parseNutritionJson(content);
        }

        throw new RuntimeException("Groq no devolvio sugerencias validas para el texto");
    }

    private String buildPrompt(MediaType type) {
        if (type == MediaType.IMAGE) {
            return """
                    Eres un experto en nutricion visual. Analizas fotos de comida y estimas macros.
                    Responde UNICAMENTE con un objeto JSON valido con este formato:
                    {"calories": numero entero, "protein": numero float, "carbs": numero float, "fats": numero float}
                    """;
        }
        return """
                Eres un experto en nutricion. Escucha atentamente la descripcion de la comida en el audio y estima los macros.
                La persona describe lo que comio (ingredientes, porciones, tipo de comida). Usa esa informacion para calcular.
                Si no puedes entender el audio claramente, estima basandote en el contexto de la descripcion.
                Responde UNICAMENTE con un objeto JSON valido, sin texto adicional, con este formato exacto:
                {"calories": numero entero, "protein": numero float, "carbs": numero float, "fats": numero float}
                Ejemplo: {"calories": 450, "protein": 25.5, "carbs": 35.0, "fats": 18.0}
                """;
    }

    private String buildTextPrompt() {
        return """
                Eres un experto en nutricion. Analiza la descripcion textual de una comida y estima los macros.
                La persona describe lo que comio (ingredientes, porciones, tipo de comida). Usa esa informacion para calcular los valores nutricionales.
                Responde UNICAMENTE con un objeto JSON valido, sin texto adicional, con este formato exacto:
                {"calories": numero entero, "protein": numero float, "carbs": numero float, "fats": numero float}
                Ejemplo: {"calories": 450, "protein": 25.5, "carbs": 35.0, "fats": 18.0}
                """;
    }

    private NutritionProfile parseNutritionJson(String jsonText) {
        try {
            String cleanJson = jsonText.replace("```json", "").replace("```", "").trim();
            JsonNode root = objectMapper.readTree(cleanJson);
            int calories = root.path("calories").asInt(0);
            float protein = (float) root.path("protein").asDouble(0.0);
            float carbs = (float) root.path("carbs").asDouble(0.0);
            float fats = (float) root.path("fats").asDouble(0.0);
            return new NutritionProfile(calories, protein, carbs, fats);
        } catch (Exception e) {
            log.error("Error al procesar el JSON de IA ({})", e.getClass().getSimpleName());
            throw new RuntimeException("Error parseando respuesta de IA", e);
        }
    }
}
