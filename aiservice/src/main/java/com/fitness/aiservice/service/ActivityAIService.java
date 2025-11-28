package com.fitness.aiservice.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fitness.aiservice.entity.Activity;
import com.fitness.aiservice.entity.Recommendation;
import lombok.AllArgsConstructor;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Service
@Slf4j
@AllArgsConstructor
public class ActivityAIService {
    private final GeminiService geminiService;

    public Recommendation generateRecommendation(Activity activity){
        String prompt=createPromptForActivity(activity);
        String aiResponse= geminiService.getRecommndation(prompt);
        log.info("RESPONSE FROM AI {} ",aiResponse);
        return processAIResponse(activity,aiResponse);
    }

    private Recommendation processAIResponse(Activity activity, String aiResponse) {
        try{
            ObjectMapper mapper=new ObjectMapper();
            JsonNode rootNode= mapper.readTree(aiResponse);
            JsonNode textNode=rootNode.path("candidates")
                    .get(0)
                    .path("content")
                    .get("parts")
                    .get(0)
                    .path("text");
            String jsonContent= textNode.asText()
                    .replaceAll("```json\\n","")
                    .replaceAll("\\n'''","")
                    .trim();
//            log.info("RESPONSE FROM CLEANED AI {} ",jsonContent);
            JsonNode analysisJson=mapper.readTree(jsonContent);
            JsonNode analysisNode=analysisJson.path("analysis");
            StringBuilder fullAnalysis=new StringBuilder();
            addAnalysisSection(fullAnalysis,analysisNode,"overall","Overall:");
            addAnalysisSection(fullAnalysis,analysisNode,"pace","Pace:");
            addAnalysisSection(fullAnalysis,analysisNode,"heartRate","Heart Rate:");
            addAnalysisSection(fullAnalysis,analysisNode,"caloriesBurned","Calories:");
            List<String> improvements=extractImprovements(analysisJson.path("improvements"));
            List<String> suggestions=extractSuggestions(analysisJson.path("suggestions"));
            List<String> safety=extractSafetyGuidelines(analysisJson.path("safety"));

            return Recommendation.builder()
                    .activityId(activity.getId())
                    .userId(activity.getUserId())
                    .type(activity.getType().toString())
                    .recommendation(fullAnalysis.toString().trim())
                    .improvements(improvements)
                    .suggestions(suggestions)
                    .safety(safety)
                    .createdAt(LocalDateTime.now())
                    .build();
        } catch (Exception e) {
            e.printStackTrace();
            return createDefaultRecommendation(activity);
        }


    }

    private Recommendation createDefaultRecommendation(Activity activity) {
        return Recommendation.builder()
                .activityId(activity.getId())
                .userId(activity.getUserId())
                .type(activity.getType().toString())
                .recommendation("Unable togenerate detailed analysis")
                .improvements(Collections.singletonList("Continue with your current routine"))
                .suggestions(Collections.singletonList("Considert consulting a fitness consultant"))
                .safety(Arrays.asList(
                        "Always warm up before exercise",
                        "Stay hydrated",
                        "Listen to your body"
                ))
                .createdAt(LocalDateTime.now())
                .build();

    }

    private List<String> extractSafetyGuidelines(JsonNode safetyNode) {
        List<String> safety=new ArrayList<>();
        if (safetyNode.isArray()){
            safetyNode.forEach(item-> safety.add(item.asText()) );
        }
        return safety.isEmpty() ?
                Collections.singletonList("Follow general safety guidelines") :
                safety;

    }

    private List<String> extractSuggestions(JsonNode suggestionsNode) {
        List<String> suggestions=new ArrayList<>();
        if (suggestionsNode.isArray()){
            suggestionsNode.forEach(suggestion->{
                String workout= suggestion.path("workout").asText();
                String description= suggestion.path("description").asText();
                suggestions.add(String.format("%s: %s",workout,description));

            });
        }
        return suggestions.isEmpty() ?
                Collections.singletonList("No specific improvements provided") :
                suggestions;

    }

    private List<String> extractImprovements(JsonNode improvementsNode) {
        List<String> improvements=new ArrayList<>();
        if (improvementsNode.isArray()){
            improvementsNode.forEach(improvement->{
                String area= improvement.path("area").asText();
                String detail= improvement.path("recommendation").asText();
                improvements.add(String.format("%s: %s",area,detail));

            });
        }
        return improvements.isEmpty() ?
                Collections.singletonList("No specific improvements provided") :
                improvements;
    }

    //"overall": "This was an excellent" read by ai
    //Overall:This was an excellent read by language
    private void addAnalysisSection(StringBuilder fullAnalysis, JsonNode analysisNode, String key, String prefix) {
        if (!analysisNode.path(key).isMissingNode()){
            fullAnalysis.append(prefix)
                    .append(analysisNode.path(key).asText())
                    .append("\n\n");
        }
    }

    private String createPromptForActivity(Activity activity) {
        return String.format(
                "{" +
                        "\"context\": \"You are an expert fitness coach. Your task is to analyze the provided fitness activity and generate a personalized recommendation in a structured JSON format.\"," +
                        "\"activityData\": {" +
                        "\"type\": \"%s\"," +
                        "\"durationMinutes\": %d," +
                        "\"caloriesBurned\": %d," +
                        "\"additionalMetrics\": %s" +
                        "}," +
                        "\"responseFormat\": {" +
                        "\"description\": \"Your response MUST be a single, valid JSON object strictly following the schema below.\"," +
                        "\"schema\": {" +
                        "\"analysis\": {" +
                        "\"overall\": \"string (Provide a detailed overall analysis of the performance, highlighting strengths and areas for improvement.)\"," +
                        "\"pace\": \"string (Analyze the user's pace. If not available, state that and give general pace advice for this activity type.)\"," +
                        "\"heartRate\": \"string (Analyze the user's heart rate. If not available, state that and give general heart rate advice.)\"," +
                        "\"calorieBurn\": \"string (Analyze the calories burned in the context of duration and intensity.)\"" +
                        "}," +
                        "\"recommendation\": \"string (A brief, encouraging summary of the activity.)\"," +
                        "\"improvements\": [{\"area\": \"string\", \"recommendation\": \"string\"}]," +
                        "\"suggestions\": [{\"workout\": \"string\", \"description\": \"string\"}]," +
                        "\"safety\": \"array of strings (2-3 essential safety tips relevant to the activity.)\"" +
                        "}" +
                        "}" +
                        "}",
                activity.getType(),
                activity.getDuration(),
                activity.getCaloriesBurned(),
                activity.getAdditionalMetrics()
        );


    }
}


