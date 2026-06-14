package com.adtech.mcp.server.api;

import com.adtech.mcp.server.executor.ToolDispatcher;
import com.adtech.mcp.server.registry.ToolRegistry;
import com.adtech.mcp.server.registry.ToolRegistry.ToolDefinition;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/**
 * MCP Server REST API.
 *
 * GET  /mcp/tools              — return list of all available tool definitions
 * POST /mcp/tools/{toolName}   — execute a tool with the given args
 * GET  /mcp/health             — health check
 */
@Slf4j
@RestController
@RequestMapping("/mcp")
@RequiredArgsConstructor
public class McpController {

    private final ToolRegistry toolRegistry;
    private final ToolDispatcher toolDispatcher;

    @GetMapping("/tools")
    public ResponseEntity<List<ToolDefinition>> getTools() {
        log.info("Tool registry requested — returning {} tools", toolRegistry.getAllToolDefinitions().size());
        return ResponseEntity.ok(toolRegistry.getAllToolDefinitions());
    }

    @PostMapping("/tools/{toolName}")
    public ResponseEntity<Map<String, Object>> executeTool(
            @PathVariable String toolName,
            @RequestBody(required = false) Map<String, Object> args) {

        Map<String, Object> safeArgs = args != null ? args : Map.of();
        log.info("Tool execution requested: {} args={}", toolName, safeArgs);

        try {
            Map<String, Object> result = toolDispatcher.dispatch(toolName, safeArgs);
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("Tool execution failed for {}: {}", toolName, e.getMessage());
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", e.getMessage(), "tool", toolName));
        }
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        return ResponseEntity.ok(Map.of(
                "status", "UP",
                "service", "adtech-mcp-server",
                "toolCount", toolRegistry.getAllToolDefinitions().size()
        ));
    }
}
