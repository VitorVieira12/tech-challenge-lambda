package com.lambda;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyRequestEvent;
import com.amazonaws.services.lambda.runtime.events.APIGatewayProxyResponseEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lambda.model.Cliente;
import com.lambda.util.CpfValidator;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * Handler Lambda para autenticação por CPF
 */
public class AuthHandler implements RequestHandler<APIGatewayProxyRequestEvent, APIGatewayProxyResponseEvent> {
    
    private static final String DB_HOST = System.getenv("DB_HOST");
    private static final String DB_USER = System.getenv("DB_USERNAME");
    private static final String DB_PASS = System.getenv("DB_PASSWORD");
    private static final String JWT_SECRET = System.getenv("JWT_SECRET");
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Override
    public APIGatewayProxyResponseEvent handleRequest(APIGatewayProxyRequestEvent input, Context context) {
        context.getLogger().log("Recebendo requisição de autenticação");
        
        try {
            // 1. Parse request body
            Map<String, String> body = objectMapper.readValue(input.getBody(), Map.class);
            String cpf = body.get("cpf");
            
            context.getLogger().log("CPF recebido: " + cpf);

            // 2. Validar CPF
            if (!CpfValidator.validar(cpf)) {
                context.getLogger().log("CPF inválido: " + cpf);
                return errorResponse(400, "CPF inválido");
            }

            // 3. Buscar cliente no banco de dados
            Cliente cliente = buscarCliente(cpf, context);
            if (cliente == null) {
                context.getLogger().log("Cliente não encontrado: " + cpf);
                return errorResponse(401, "Cliente não encontrado");
            }
            
            if (!cliente.isAtivo()) {
                context.getLogger().log("Cliente inativo: " + cpf);
                return errorResponse(401, "Cliente inativo");
            }

            // 4. Gerar JWT
            String token = gerarJWT(cliente);
            context.getLogger().log("Token gerado com sucesso para cliente: " + cliente.getId());

            // 5. Montar resposta
            Map<String, Object> response = new HashMap<>();
            response.put("token", token);
            response.put("type", "Bearer");
            response.put("expiresIn", 86400000); // 24 horas
            response.put("clienteId", cliente.getId());
            response.put("clienteNome", cliente.getNome());

            return successResponse(200, objectMapper.writeValueAsString(response));

        } catch (Exception e) {
            context.getLogger().log("Erro ao processar requisição: " + e.getMessage());
            e.printStackTrace();
            return errorResponse(500, "Erro interno do servidor");
        }
    }

    /**
     * Busca cliente no banco de dados por CPF
     */
    private Cliente buscarCliente(String cpf, Context context) {
        String sql = "SELECT id, nome, cpf_cnpj, contato, ativo FROM clientes WHERE cpf_cnpj = ?";
        
        try (Connection conn = DriverManager.getConnection(
                "jdbc:postgresql://" + DB_HOST, DB_USER, DB_PASS);
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, cpf);
            ResultSet rs = stmt.executeQuery();
            
            if (rs.next()) {
                Cliente cliente = new Cliente();
                cliente.setId(rs.getLong("id"));
                cliente.setNome(rs.getString("nome"));
                cliente.setCpfCnpj(rs.getString("cpf_cnpj"));
                cliente.setContato(rs.getString("contato"));
                cliente.setAtivo(rs.getBoolean("ativo"));
                
                context.getLogger().log("Cliente encontrado: " + cliente.getNome());
                return cliente;
            }
            
            context.getLogger().log("Nenhum cliente encontrado com CPF: " + cpf);
            return null;
            
        } catch (SQLException e) {
            context.getLogger().log("Erro ao consultar banco de dados: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Gera token JWT para o cliente
     */
    private String gerarJWT(Cliente cliente) {
        Date now = new Date();
        Date expiration = new Date(now.getTime() + 86400000); // 24 horas

        return Jwts.builder()
                .setSubject(cliente.getCpfCnpj())
                .claim("clienteId", cliente.getId())
                .claim("nome", cliente.getNome())
                .setIssuedAt(now)
                .setExpiration(expiration)
                .signWith(SignatureAlgorithm.HS256, JWT_SECRET.getBytes())
                .compact();
    }

    /**
     * Monta resposta de sucesso
     */
    private APIGatewayProxyResponseEvent successResponse(int statusCode, String body) {
        APIGatewayProxyResponseEvent response = new APIGatewayProxyResponseEvent();
        response.setStatusCode(statusCode);
        response.setBody(body);
        
        Map<String, String> headers = new HashMap<>();
        headers.put("Content-Type", "application/json");
        headers.put("Access-Control-Allow-Origin", "*");
        response.setHeaders(headers);
        
        return response;
    }

    /**
     * Monta resposta de erro
     */
    private APIGatewayProxyResponseEvent errorResponse(int statusCode, String message) {
        String body = String.format("{\"message\":\"%s\",\"statusCode\":%d}", message, statusCode);
        return successResponse(statusCode, body);
    }
}


