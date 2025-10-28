package com.example;

import org.apache.http.HttpHost;
import org.apache.http.client.CredentialsProvider;
import org.apache.http.impl.client.BasicCredentialsProvider;
import org.apache.http.impl.nio.client.HttpAsyncClientBuilder;
import org.opensearch.action.index.IndexRequest;
import org.opensearch.action.index.IndexResponse;
import org.opensearch.client.RequestOptions;
import org.opensearch.client.RestClient;
import org.opensearch.client.RestClientBuilder;
import org.opensearch.client.RestHighLevelClient;

import java.io.IOException;
import java.util.HashMap;
import java.util.UUID;

public class AddDocuments {
    public static void main(String[] args) throws IOException {
        final CredentialsProvider credentialsProvider = new BasicCredentialsProvider();
        RestClientBuilder builder = RestClient.builder(new HttpHost("localhost", 9200, "http"))
                .setHttpClientConfigCallback(new RestClientBuilder.HttpClientConfigCallback() {
                    @Override
                    public HttpAsyncClientBuilder customizeHttpClient(HttpAsyncClientBuilder httpClientBuilder) {
                        return httpClientBuilder.setDefaultCredentialsProvider(credentialsProvider);
                    }
                });
        RestHighLevelClient client = new RestHighLevelClient(builder);

        for(int i =0;i<5;i++){
            IndexRequest request = new IndexRequest("custom-index"); //Add a document to the custom-index we created.
            String id = UUID.randomUUID().toString();
            request.id(id); //Assign an ID to the document.

            HashMap<String, String> stringMapping = new HashMap<>();
            stringMapping.put("message:", "Testing Java REST client " +id);
            request.source(stringMapping); //Place your content into the index's source.
            IndexResponse indexResponse = client.index(request, RequestOptions.DEFAULT);
            System.out.println("index response : " +indexResponse);
        }
        client.close();
    }
}
