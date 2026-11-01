package com.shatayu.clinicmgmt.service;

import com.shatayu.clinicmgmt.entity.Panchkarma;
import com.shatayu.clinicmgmt.repository.PanchkarmaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class PanchkarmaService {

    @Autowired
    private PanchkarmaRepository panchkarmaRepository;

    public List<Panchkarma> getAllPanchkarma() {
        return panchkarmaRepository.findAll();
    }

    public Panchkarma savePanchkarma(Panchkarma panchkarma) {
        return panchkarmaRepository.save(panchkarma);
    }

    public void deletePanchkarma(Long panchkarmaId) {
        panchkarmaRepository.deleteById(panchkarmaId);
    }
}
