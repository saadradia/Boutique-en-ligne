package com.boutique.order.entity;

public enum OrderStatus {
    PENDING,    // créée, vérifications / réservation en cours
    CONFIRMED,  // client valide, stock réservé, commande enregistrée
    CANCELLED   // échec de traitement ou annulation (stock libéré le cas échéant)
}
