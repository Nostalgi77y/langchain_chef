package com.aichef.controller;
import com.aichef.service.DishImageService;
import org.springframework.web.bind.annotation.*;
import java.util.Map;
@RestController @RequestMapping("/api/images")
public class ImageController{
 private final DishImageService service;public ImageController(DishImageService s){service=s;}
 @PostMapping("/generate") public Map<String,String> generate(@RequestBody Map<String,String> body)throws Exception{return Map.of("url",service.generate(body.getOrDefault("dishName","家常菜")));}
}

