package com.lumina.dbui.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class TableService {

    private final JdbcTemplate jdbcTemplate;

    public TableService(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public String getTableStructure(String database, String table) {
        jdbcTemplate.execute("USE [" + database + "]");

        // Get columns
        List<String> columns = jdbcTemplate.query(
                "select c.name as COLUMN_NAME, t.name as DATA_TYPE, c.length as LENGTH, c.status, c.cdefault " +
                        "from syscolumns c " +
                        "join systypes t on c.usertype = t.usertype " +
                        "where c.id = OBJECT_ID(?) " +
                        "order by c.colid",
                (rs, rowNum) -> {
                    String col = rs.getString("COLUMN_NAME");
                    String type = rs.getString("DATA_TYPE");
                    int len = rs.getInt("LENGTH");
                    int status = rs.getInt("status");
                    String nullability = (status & 8) == 8 ? "NOT NULL" : "NULL";
                    return (len > 0 ? col + " " + type + "(" + len + ")" : col + " " + type) + " " + nullability;
                },
                table

        );

        List<String> constraints = jdbcTemplate.query(
                "select so.name as CONSTRAINT_NAME, so.type as CONSTRAINT_TYPE, sc.name as COLUMN_NAME " +
                        "from sysconstraints con " +
                        "join sysobjects so on con.constrid = so.id " +
                        "left join syscolumns sc on con.tableid = sc.id and con.colid = sc.colid " +
                        "where con.tableid = OBJECT_ID(?)",
                (rs, rowNum) -> {
                    String type = rs.getString("CONSTRAINT_TYPE");
                    String name = rs.getString("CONSTRAINT_NAME");
                    String col = rs.getString("COLUMN_NAME");
                    switch (type) {
                        case "K":
                            return "PRIMARY KEY (" + col + ") CONSTRAINT " + name;
                        case "U":
                            return "UNIQUE (" + col + ") CONSTRAINT " + name;
                        case "R":
                            return "FOREIGN KEY (" + col + ") CONSTRAINT " + name;
                        case "C":
                            return "CHECK (" + col + ") CONSTRAINT " + name;
                        case "D":
                            return "DEFAULT (" + col + ") CONSTRAINT " + name;
                        default:
                            return "CONSTRAINT " + name + " (" + col + ")";
                    }
                },
                table
        );

        if (columns.isEmpty()) {
            return null;
        }

        String structure = "Columns:\n" +
                columns.stream().collect(Collectors.joining("\n")) +
                "\n\nConstraints:\n" +
                (constraints.isEmpty() ? "None" : constraints.stream().collect(Collectors.joining("\n")));

        return structure;
    }
}
