package com.example.depwatch.parser;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;

@Component
class PackageJsonParser implements ManifestParser {

    private final ObjectMapper mapper = new ObjectMapper();

    @Override
    public Ecosystem ecosystem() {
        return Ecosystem.NPM;
    }

    @Override
    public List<Dependency> parse(InputStream in) throws ManifestParseException {
        try {
            JsonNode root = mapper.readTree(in);
            if (root == null || !root.isObject()) {
                throw new ManifestParseException("Invalid package.json: expected a JSON object");
            }
            List<Dependency> out = new ArrayList<>();
            for (String section : List.of("dependencies", "devDependencies", "peerDependencies")) {
                JsonNode block = root.path(section);
                if (!block.isObject()) continue;
                block.fields().forEachRemaining(e ->
                    out.add(new Dependency(e.getKey(), e.getValue().asText(null))));
            }
            return out;
        } catch (IOException e) {
            throw new ManifestParseException("Could not read package.json", e);
        }
    }
}
