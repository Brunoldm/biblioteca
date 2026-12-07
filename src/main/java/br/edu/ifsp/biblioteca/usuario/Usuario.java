package br.edu.ifsp.biblioteca.usuario;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Usuario {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(nullable = false, unique = true, length = 254)
    private String email;

    @Column(nullable = false)
    private String senhaHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private PapelUsuario papel;

    protected Usuario() {
    }

    public Usuario(String nome, String email, String senhaHash) {
        this.nome = nome;
        this.email = email;
        this.senhaHash = senhaHash;
        this.papel = PapelUsuario.LEITOR;
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getEmail() {
        return email;
    }

    public PapelUsuario getPapel() {
        return papel;
    }

    String getSenhaHash() {
        return senhaHash;
    }

    void tornarAdministrador() {
        this.papel = PapelUsuario.ADMIN;
    }

    void tornarOperador() {
        boolean contaEhAdministradora = papel == PapelUsuario.ADMIN;
        if (contaEhAdministradora) {
            throw new IllegalStateException("Administradores já têm acesso às operações");
        }
        papel = PapelUsuario.OPERADOR;
    }

    public void atualizarPerfil(String nome, String email) {
        this.nome = nome;
        this.email = email;
    }

}