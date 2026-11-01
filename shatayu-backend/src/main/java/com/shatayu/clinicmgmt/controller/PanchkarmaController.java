package com.shatayu.clinicmgmt.controller;

import com.shatayu.clinicmgmt.entity.Panchkarma;
import com.shatayu.clinicmgmt.service.PanchkarmaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@CrossOrigin(origins = "http://localhost:5173")
public class PanchkarmaController {

    Logger logger = LoggerFactory.getLogger(PanchkarmaController.class);

    @Autowired
    private PanchkarmaService panchkarmaService;

    @GetMapping("/panchkarmas")
    public List<Panchkarma> getAllPanchkarma() {
        logger.info("Fetching all panchkarma types");
        return panchkarmaService.getAllPanchkarma();
    }

    @PostMapping("/panchkarmaType")
    public Panchkarma savePanchkarma(@RequestBody Panchkarma panchkarma) {
        logger.info("Saving panchkarma type: {}", panchkarma);
        return panchkarmaService.savePanchkarma(panchkarma);
    }

    @DeleteMapping("/panchkarmaType/{panchkarmaId}")
    public void deletePanchkarma(@PathVariable Long panchkarmaId) {
        logger.info("Deleting panchkarma type with id: {}", panchkarmaId);
        panchkarmaService.deletePanchkarma(panchkarmaId);
    }
}
