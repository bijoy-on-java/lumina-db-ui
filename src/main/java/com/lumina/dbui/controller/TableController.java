package com.lumina.dbui.controller;

import com.lumina.dbui.service.TableService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api")
public class TableController {

    private final JdbcTemplate jdbcTemplate;
    private final TableService tableService;

    @Autowired
    public TableController(JdbcTemplate jdbcTemplate, TableService tableService) {
        this.jdbcTemplate = jdbcTemplate;
        this.tableService = tableService;
    }

    @GetMapping("/tables")
    public List<String> getTables(@RequestParam String database) {
        jdbcTemplate.execute("USE [" + database + "]");
        return jdbcTemplate.queryForList(
                "select name as TABLE_NAME from sysobjects where type = 'U' order by name",
                String.class
        );
    }

    @GetMapping(value = "/table/structure", produces = MediaType.TEXT_PLAIN_VALUE)
    public ResponseEntity<String> getTableStructure(
            @RequestParam String database,
            @RequestParam String table) {
        String structure = tableService.getTableStructure(database, table);
        if (structure == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(structure);
    }
}