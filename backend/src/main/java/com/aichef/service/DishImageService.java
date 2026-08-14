package com.aichef.service;

import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import java.nio.file.*;
import java.net.URI;
import java.util.*;

@Service
public class DishImageService {
    private final RestClient dashscope=RestClient.builder().baseUrl("https://dashscope.aliyuncs.com")
            .requestFactory(new HttpComponentsClientHttpRequestFactory()).build();
    private final String apiKey; private final String model;
    public DishImageService(@Value("${chef.model.api-key}")String key,@Value("${chef.image-model}")String model){this.apiKey=key;this.model=model;}
    public synchronized String generate(String dishName)throws Exception{
        String safeName=dishName.replaceAll("[^\\p{L}\\p{N}-]","_");Path dir=Paths.get("data","images");Files.createDirectories(dir);Path target=dir.resolve(safeName+".jpg");
        if(Files.exists(target))return "/generated-images/"+target.getFileName();
        Map<String,Object> body=Map.of("model",model,"input",Map.of("prompt","专业中式美食摄影，菜品："+dishName+"。真实可食用，餐厅摆盘，暖色自然光，俯拍近景，无文字，无人物"),"parameters",Map.of("style","<photography>","size","1024*1024","n",1));
        JsonNode created=dashscope.post().uri("/api/v1/services/aigc/text2image/image-synthesis").header("Authorization","Bearer "+apiKey).header("X-DashScope-Async","enable").contentType(MediaType.APPLICATION_JSON).body(body).retrieve().body(JsonNode.class);
        String taskId=created==null?"":created.path("output").path("task_id").asText();if(taskId.isBlank())throw new IllegalStateException("图片生成任务创建失败");
        for(int i=0;i<36;i++){Thread.sleep(2500);JsonNode task=dashscope.get().uri("/api/v1/tasks/"+taskId).header("Authorization","Bearer "+apiKey).retrieve().body(JsonNode.class);String status=task.path("output").path("task_status").asText();if("SUCCEEDED".equals(status)){String url=task.path("output").path("results").path(0).path("url").asText();byte[] bytes;try(var stream=URI.create(url).toURL().openStream()){bytes=stream.readAllBytes();}Files.write(target,bytes);return "/generated-images/"+target.getFileName();}if("FAILED".equals(status))throw new IllegalStateException("图片生成失败");}
        throw new IllegalStateException("图片生成超时");
    }
}
