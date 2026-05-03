package com.hanzi.coach.service;

import com.hanzi.coach.model.CharacterTemplate;
import com.hanzi.coach.model.Point;
import com.hanzi.coach.model.StrokeDirection;
import com.hanzi.coach.repository.CharacterTemplateRepository;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
public class TemplateService {
    
    private final CharacterTemplateRepository templateRepository;
    
    public CharacterTemplate getTemplate(String character) {
        Optional<CharacterTemplate> template = templateRepository.findByCharacter(character);
        return template.orElse(null);
    }
    
    public CharacterTemplate saveTemplate(CharacterTemplate template) {
        log.info("保存汉字模板: {}", template.getCharacter());
        return templateRepository.save(template);
    }
    
    public List<CharacterTemplate> getAllTemplates() {
        return templateRepository.findAll();
    }
    
    public void deleteTemplate(Long id) {
        templateRepository.deleteById(id);
    }
    
    public CharacterTemplate updateTemplate(Long id, CharacterTemplate updatedTemplate) {
        return templateRepository.findById(id)
                .map(template -> {
                    template.setCharacter(updatedTemplate.getCharacter());
                    template.setTotalStrokes(updatedTemplate.getTotalStrokes());
                    template.setStrokeOrder(updatedTemplate.getStrokeOrder());
                    template.setTemplateData(updatedTemplate.getTemplateData());
                    template.setStandardDirections(updatedTemplate.getStandardDirections());
                    template.setStrokeSequence(updatedTemplate.getStrokeSequence());
                    return templateRepository.save(template);
                })
                .orElseThrow(() -> new RuntimeException("模板不存在: " + id));
    }
    
    @PostConstruct
    public void initializeDefaultTemplates() {
        log.info("初始化默认汉字模板...");
        
        if (templateRepository.count() == 0) {
            createYiTemplate();
            createErTemplate();
            createSanTemplate();
            createShiTemplate();
            createRenTemplate();
            log.info("默认模板初始化完成");
        } else {
            log.info("数据库中已有 {} 个模板，跳过初始化", templateRepository.count());
        }
    }
    
    private void createYiTemplate() {
        List<List<Point>> strokes = new ArrayList<>();
        
        List<Point> stroke1 = new ArrayList<>();
        stroke1.add(Point.builder().x(100).y(150).timestamp(0).build());
        stroke1.add(Point.builder().x(150).y(150).timestamp(100).build());
        stroke1.add(Point.builder().x(200).y(150).timestamp(200).build());
        stroke1.add(Point.builder().x(250).y(150).timestamp(300).build());
        stroke1.add(Point.builder().x(300).y(150).timestamp(400).build());
        strokes.add(stroke1);
        
        List<StrokeDirection> directions = List.of(StrokeDirection.HORIZONTAL_RIGHT);
        
        CharacterTemplate template = CharacterTemplate.builder()
                .character("一")
                .totalStrokes(1)
                .strokeOrder("横")
                .standardDirections(directions)
                .strokeSequence(List.of(1))
                .build();
        template.setTemplateStrokes(strokes);
        
        templateRepository.save(template);
        log.debug("创建模板: 一");
    }
    
    private void createErTemplate() {
        List<List<Point>> strokes = new ArrayList<>();
        
        List<Point> stroke1 = new ArrayList<>();
        stroke1.add(Point.builder().x(100).y(120).timestamp(0).build());
        stroke1.add(Point.builder().x(200).y(120).timestamp(200).build());
        stroke1.add(Point.builder().x(300).y(120).timestamp(400).build());
        strokes.add(stroke1);
        
        List<Point> stroke2 = new ArrayList<>();
        stroke2.add(Point.builder().x(80).y(200).timestamp(500).build());
        stroke2.add(Point.builder().x(180).y(200).timestamp(700).build());
        stroke2.add(Point.builder().x(280).y(200).timestamp(900).build());
        stroke2.add(Point.builder().x(320).y(200).timestamp(1000).build());
        strokes.add(stroke2);
        
        List<StrokeDirection> directions = List.of(
                StrokeDirection.HORIZONTAL_RIGHT,
                StrokeDirection.HORIZONTAL_RIGHT
        );
        
        CharacterTemplate template = CharacterTemplate.builder()
                .character("二")
                .totalStrokes(2)
                .strokeOrder("横、横")
                .standardDirections(directions)
                .strokeSequence(List.of(1, 2))
                .build();
        template.setTemplateStrokes(strokes);
        
        templateRepository.save(template);
        log.debug("创建模板: 二");
    }
    
    private void createSanTemplate() {
        List<List<Point>> strokes = new ArrayList<>();
        
        List<Point> stroke1 = new ArrayList<>();
        stroke1.add(Point.builder().x(120).y(80).timestamp(0).build());
        stroke1.add(Point.builder().x(200).y(80).timestamp(200).build());
        stroke1.add(Point.builder().x(280).y(80).timestamp(400).build());
        strokes.add(stroke1);
        
        List<Point> stroke2 = new ArrayList<>();
        stroke2.add(Point.builder().x(100).y(160).timestamp(500).build());
        stroke2.add(Point.builder().x(200).y(160).timestamp(700).build());
        stroke2.add(Point.builder().x(300).y(160).timestamp(900).build());
        strokes.add(stroke2);
        
        List<Point> stroke3 = new ArrayList<>();
        stroke3.add(Point.builder().x(80).y(240).timestamp(1000).build());
        stroke3.add(Point.builder().x(180).y(240).timestamp(1200).build());
        stroke3.add(Point.builder().x(280).y(240).timestamp(1400).build());
        stroke3.add(Point.builder().x(320).y(240).timestamp(1500).build());
        strokes.add(stroke3);
        
        List<StrokeDirection> directions = List.of(
                StrokeDirection.HORIZONTAL_RIGHT,
                StrokeDirection.HORIZONTAL_RIGHT,
                StrokeDirection.HORIZONTAL_RIGHT
        );
        
        CharacterTemplate template = CharacterTemplate.builder()
                .character("三")
                .totalStrokes(3)
                .strokeOrder("横、横、横")
                .standardDirections(directions)
                .strokeSequence(List.of(1, 2, 3))
                .build();
        template.setTemplateStrokes(strokes);
        
        templateRepository.save(template);
        log.debug("创建模板: 三");
    }
    
    private void createShiTemplate() {
        List<List<Point>> strokes = new ArrayList<>();
        
        List<Point> stroke1 = new ArrayList<>();
        stroke1.add(Point.builder().x(100).y(120).timestamp(0).build());
        stroke1.add(Point.builder().x(200).y(120).timestamp(200).build());
        stroke1.add(Point.builder().x(300).y(120).timestamp(400).build());
        strokes.add(stroke1);
        
        List<Point> stroke2 = new ArrayList<>();
        stroke2.add(Point.builder().x(200).y(50).timestamp(500).build());
        stroke2.add(Point.builder().x(200).y(120).timestamp(700).build());
        stroke2.add(Point.builder().x(200).y(200).timestamp(900).build());
        stroke2.add(Point.builder().x(200).y(280).timestamp(1100).build());
        strokes.add(stroke2);
        
        List<StrokeDirection> directions = List.of(
                StrokeDirection.HORIZONTAL_RIGHT,
                StrokeDirection.VERTICAL_DOWN
        );
        
        CharacterTemplate template = CharacterTemplate.builder()
                .character("十")
                .totalStrokes(2)
                .strokeOrder("横、竖")
                .standardDirections(directions)
                .strokeSequence(List.of(1, 2))
                .build();
        template.setTemplateStrokes(strokes);
        
        templateRepository.save(template);
        log.debug("创建模板: 十");
    }
    
    private void createRenTemplate() {
        List<List<Point>> strokes = new ArrayList<>();
        
        List<Point> stroke1 = new ArrayList<>();
        stroke1.add(Point.builder().x(200).y(80).timestamp(0).build());
        stroke1.add(Point.builder().x(150).y(150).timestamp(200).build());
        stroke1.add(Point.builder().x(100).y(220).timestamp(400).build());
        stroke1.add(Point.builder().x(80).y(280).timestamp(600).build());
        strokes.add(stroke1);
        
        List<Point> stroke2 = new ArrayList<>();
        stroke2.add(Point.builder().x(200).y(80).timestamp(700).build());
        stroke2.add(Point.builder().x(250).y(150).timestamp(900).build());
        stroke2.add(Point.builder().x(300).y(220).timestamp(1100).build());
        stroke2.add(Point.builder().x(320).y(280).timestamp(1300).build());
        strokes.add(stroke2);
        
        List<StrokeDirection> directions = List.of(
                StrokeDirection.DIAGONAL_DOWN_LEFT,
                StrokeDirection.DIAGONAL_DOWN_RIGHT
        );
        
        CharacterTemplate template = CharacterTemplate.builder()
                .character("人")
                .totalStrokes(2)
                .strokeOrder("撇、捺")
                .standardDirections(directions)
                .strokeSequence(List.of(1, 2))
                .build();
        template.setTemplateStrokes(strokes);
        
        templateRepository.save(template);
        log.debug("创建模板: 人");
    }
}
