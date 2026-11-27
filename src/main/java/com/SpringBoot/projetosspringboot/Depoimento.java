
package com.SpringBoot.projetosspringboot;

public class Depoimento {

    private Integer id;
    private String nome;
    private String texto;
    private String foto;

    public Depoimento() {
    }

    public Depoimento(Integer id, String nome, String texto, String foto) {
        this.id = id;
        this.nome = nome;
        this.texto = texto;
        this.foto = foto;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getTexto() {
        return texto;
    }

    public void setTexto(String texto) {
        this.texto = texto;
    }

    public String getFoto() {
        return foto;
    }

    public void setFoto(String foto) {
        this.foto = foto;
    }
}
