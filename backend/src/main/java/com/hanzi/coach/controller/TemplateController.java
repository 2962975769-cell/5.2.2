package com.hanzi.coach.controller;

import com.hanzi.coach.model.CharacterTemplate;
import com.hanzi.coach.service.TemplateService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@Slf4j
@RestController
@RequestMapping("/api/templates")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class TemplateController {
    
    private final TemplateService templateService;
    
    @GetMapping
    public ResponseEntity<List<CharacterTemplate>> getAllTemplates() {
        return ResponseEntity.ok(templateService.getAllTemplates());
    }
    
    @GetMapping("/{character}")
    public ResponseEntity<CharacterTemplate> getTemplate(@PathVariable String character) {
        CharacterTemplate template = templateService.getTemplate(character);
        if (template == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(template);
    }
    
    @PostMapping
    public ResponseEntity<CharacterTemplate> createTemplate(@RequestBody CharacterTemplate template) {
        log.info("创建汉字模板: {}", template.getCharacter());
        CharacterTemplate saved = templateService.saveTemplate(template);
        return ResponseEntity.ok(saved);
    }
    
    @PutMapping("/{id}")
    public ResponseEntity<CharacterTemplate> updateTemplate(
            @PathVariable Long id, 
            @RequestBody CharacterTemplate template) {
        try {
            CharacterTemplate updated = templateService.updateTemplate(id, template);
            return ResponseEntity.ok(updated);
        } catch (RuntimeException e) {
            return ResponseEntity.notFound().build();
        }
    }
    
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteTemplate(@PathVariable Long id) {
        templateService.deleteTemplate(id);
        return ResponseEntity.noContent().build();
    }
}
