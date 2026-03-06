package com.example.myapplication;

public class PersonalModel {
    private String cedula;
    private String nombre;

    public PersonalModel(String cedula, String nombre) {
        this.cedula = cedula;
        this.nombre = nombre;
    }

    public String getCedula() { return cedula; }
    public String getNombre() { return nombre; }
}
