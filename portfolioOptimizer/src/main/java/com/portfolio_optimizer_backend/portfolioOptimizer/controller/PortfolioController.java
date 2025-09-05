package com.portfolio_optimizer_backend.portfolioOptimizer.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/portfolio")
public class PortfolioController {

    @PostMapping("/optimize")
    public ResponseEntity<Map<String,Object>> optimize(@RequestBody Map<String,Object> form) {
        int stocks = Integer.parseInt(form.get("stocks").toString());
        int risk   = Integer.parseInt(form.get("risk").toString());

        // Mock allocation list
        List<Map<String,Object>> alloc = new ArrayList<>();
        for (int i = 1; i <= stocks; i++) {
            Map<String,Object> s = new HashMap<>();
            s.put("company",   "Company " + i);
            s.put("stock",     "STK"     + i);
            s.put("weight",    String.format("%.2f", 100.0/stocks));
            s.put("return",    (10 + i));
            s.put("volatility",(5  + i));
            s.put("beta",      String.format("%.2f", 0.8 + i*0.1));
            alloc.add(s);
        }

        // Mock metrics map
        Map<String,Object> metrics = Map.of(
                "expectedReturn", risk * 0.2,
                "volatility",     risk * 0.15,
                "sharpeRatio",    risk / 10.0,
                "var95",         -risk * 0.13,
                "cvar95",        -risk * 0.16,
                "roi5yr",        risk * 1.2
        );

        Map<String,Object> resp = new HashMap<>();
        resp.put("allocation", alloc);
        resp.put("metrics",    metrics);

        return ResponseEntity.ok(resp);
    }
}
