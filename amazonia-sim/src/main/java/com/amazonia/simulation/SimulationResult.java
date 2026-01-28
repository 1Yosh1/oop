package com.amazonia.simulation;

public record SimulationResult(double throughput, double totalEnergy, double score) {
    // Score = Throughput / Energy (Efficiency)
}