package com.aichef.service;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.*;

class RagClientTest {
    @Test
    void parsesPythonSnakeCaseResponse() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/retrieve", exchange -> {
            byte[] body = """
                    {"success":true,"query":"鸡肉","message":"检索成功","documents":[
                    {"file_name":"食品安全.txt","chunk_id":"abc-1","file_type":"txt","content":"鸡肉需充分加热","score":0.91}]}
                    """.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json; charset=utf-8");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();
        try {
            RagClient client = new RagClient("http://127.0.0.1:" + server.getAddress().getPort(), true, 5, 500, 1000);
            RagClient.RagResult result = client.retrieve("鸡肉");
            assertTrue(result.hasKnowledge());
            assertEquals("食品安全.txt", result.documents().get(0).fileName());
            assertTrue(result.asPromptContext().contains("鸡肉需充分加热"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void unavailablePythonDoesNotThrow() {
        RagClient client = new RagClient("http://127.0.0.1:1", true, 5, 100, 100);
        RagClient.RagResult result = client.retrieve("番茄保存");
        assertFalse(result.success());
        assertTrue(result.documents().isEmpty());
        assertTrue(result.message().startsWith("RAG_UNAVAILABLE"));
    }
}
