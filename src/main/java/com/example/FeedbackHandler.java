package com.example;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.LambdaLogger;

import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.PutItemRequest;
import software.amazon.awssdk.regions.Region;

import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class FeedbackHandler implements RequestHandler<Map<String,Object>, Map<String,Object>> {

    private static final String TABLE_NAME = System.getenv("TABLE_NAME");
    private static final DynamoDbClient dynamoClient = DynamoDbClient.builder()
                                                        .region(Region.EU_NORTH_1)
                                                        .build();
    private static final ObjectMapper mapper = new ObjectMapper();

    @Override
    public Map<String, Object> handleRequest(Map<String,Object> input, Context context) {
        LambdaLogger logger = context.getLogger();

        try {
            Map<String, Object> body;
            if (input.containsKey("body")) {
                String bodyJson = (String) input.get("body");
                body = mapper.readValue(bodyJson, Map.class);
            } else {
                body = input;
            }

            String feedbackId = UUID.randomUUID().toString();

            Map<String, AttributeValue> item = new HashMap<>();
            item.put("FeedbackID", AttributeValue.builder().s(feedbackId).build());
            item.put("name", AttributeValue.builder().s((String) body.getOrDefault("name", "")).build());
            item.put("email", AttributeValue.builder().s((String) body.getOrDefault("email", "")).build());
            item.put("address", AttributeValue.builder().s((String) body.getOrDefault("address", "")).build());
            item.put("phone", AttributeValue.builder().s((String) body.getOrDefault("phone", "")).build());
            item.put("feedback", AttributeValue.builder().s((String) body.getOrDefault("feedback", "")).build());
            item.put("timestamp", AttributeValue.builder().s(java.time.Instant.now().toString()).build());

            PutItemRequest request = PutItemRequest.builder()
                                        .tableName(TABLE_NAME)
                                        .item(item)
                                        .build();

            dynamoClient.putItem(request);

            // Construct API Gateway proxy integration response
            Map<String, Object> response = new HashMap<>();
            response.put("statusCode", 200);

            Map<String, String> headers = new HashMap<>();
            headers.put("Content-Type", "application/json");
            headers.put("Access-Control-Allow-Origin", "*");  // Change "*" to your specific domain if needed

            response.put("headers", headers);
            response.put("isBase64Encoded", false);
            response.put("body", "{\"message\":\"Feedback submitted successfully.\"}");

            return response;

        } catch (Exception e) {
            logger.log("Error: " + e.getMessage());

            Map<String, Object> errorResponse = new HashMap<>();
            errorResponse.put("statusCode", 500);

            Map<String, String> headers = new HashMap<>();
            headers.put("Content-Type", "application/json");
            headers.put("Access-Control-Allow-Origin", "*");  // Match above header

            errorResponse.put("headers", headers);
            errorResponse.put("isBase64Encoded", false);
            errorResponse.put("body", "{\"error\":\"Could not save feedback\",\"details\":\"" + e.getMessage() + "\"}");

            return errorResponse;
        }
    }
}