package com.example.strechbreak.domain.model

enum class PostureZone(
    val displayName: String,
    val contextSubtitle: String
) {
    NECK("Cuello", "Postura cabeza abajo / Galaxy Buds"),
    BACK("Espalda", "Postura sentada o encorvada"),
    ARMS("Brazos y Hombros", "Sostener el teléfono"),
    GENERAL("Movilidad Básica", "Pausa activa general")
}
