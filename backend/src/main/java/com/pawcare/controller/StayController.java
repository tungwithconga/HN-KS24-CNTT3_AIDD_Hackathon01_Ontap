package com.pawcare.controller;
import com.pawcare.dto.*;
import com.pawcare.model.Stay;
import com.pawcare.service.StayService;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;
@RestController @RequestMapping("/api/stays")
public class StayController {
 private final StayService service; public StayController(StayService service){this.service=service;}
 @GetMapping public Map<String,Object> list(@RequestParam(required=false) String name,@RequestParam(required=false) String status){return Map.of("stays",service.listStays(name,status));}
 @PostMapping public ResponseEntity<Map<String,Stay>> create(@RequestBody(required=false) CreateStayRequest request){return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("stay",service.createStay(request)));}
 @DeleteMapping("/{id}") public Map<String,Stay> cancel(@PathVariable Long id){return Map.of("stay",service.cancelStay(id));}
 @PutMapping("/{id}/reschedule") public Map<String,Object> reschedule(@PathVariable Long id,@RequestBody Map<String,String> body){return service.rescheduleStay(id,body==null?null:body.get("newDate"));}
 @GetMapping("/{id}/history") public Map<String,Object> history(@PathVariable Long id){return Map.of("history",service.getHistory(id));}
 @PostMapping("/{id}/complete") public Map<String,Stay> complete(@PathVariable Long id,@RequestBody(required=false) CompleteStayRequest request){return Map.of("stay",service.completeStay(id,request));}
 @GetMapping("/report") public Map<String,Object> report(@RequestParam(required=false) String date){return service.report(date);}
}
