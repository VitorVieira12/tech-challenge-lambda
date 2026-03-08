package com.lambda.model;

import lombok.Data;

@Data
public class Cliente {
    private Long id;
    private String nome;
    private String cpfCnpj;
    private String contato;
    private boolean ativo;
}


