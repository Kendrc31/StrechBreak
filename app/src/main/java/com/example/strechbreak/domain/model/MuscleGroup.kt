package com.example.strechbreak.domain.model

enum class MuscleGroup(
    val displayName: String,
    val suggestedExercises: List<String>
) {
    LEGS(
        displayName = "Piernas",
        suggestedExercises = listOf(
            "Sentadilla",
            "Prensa de pierna",
            "Peso muerto rumano",
            "Zancadas",
            "Curl femoral"
        )
    ),
    CHEST(
        displayName = "Pecho",
        suggestedExercises = listOf(
            "Press de banca",
            "Press inclinado con mancuernas",
            "Aperturas en polea",
            "Fondos",
            "Flexiones"
        )
    ),
    BACK(
        displayName = "Espalda",
        suggestedExercises = listOf(
            "Dominadas",
            "Jalón al pecho",
            "Remo con barra",
            "Remo con mancuerna",
            "Face pull"
        )
    ),
    SHOULDERS(
        displayName = "Hombros",
        suggestedExercises = listOf(
            "Press militar",
            "Elevaciones laterales",
            "Pájaros posteriores",
            "Press Arnold"
        )
    ),
    ARMS(
        displayName = "Brazos",
        suggestedExercises = listOf(
            "Curl de bíceps con barra",
            "Curl martillo",
            "Extensión de tríceps en polea",
            "Press francés"
        )
    ),
    CORE(
        displayName = "Core",
        suggestedExercises = listOf(
            "Plancha abdominal",
            "Crunch abdominal",
            "Elevación de piernas",
            "Rueda abdominal"
        )
    )
}
