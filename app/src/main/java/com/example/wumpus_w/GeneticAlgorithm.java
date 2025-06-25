package com.example.wumpus_w;

import java.util.*;

public class GeneticAlgorithm {
    private static final int POPULATION_SIZE = 50;
    private static final double MUTATION_RATE = 0.1;
    private static final double CROSSOVER_RATE = 0.8;
    private static final int ELITE_SIZE = 5;

    private List<MainActivity.GeneticAgent> population;
    private Random random;
    private int generation;

    public GeneticAlgorithm() {
        this.population = new ArrayList<>();
        this.random = new Random();
        this.generation = 0;
        initializePopulation();
    }

    private void initializePopulation() {
        population.clear();
        for (int i = 0; i < POPULATION_SIZE; i++) {
            population.add(new MainActivity.GeneticAgent());
        }
    }

    public MainActivity.GeneticAgent getBestAgent() {
        return population.stream()
                .max(Comparator.comparingDouble(MainActivity.GeneticAgent::getFitness))
                .orElse(population.get(0));
    }

    public void evolve() {
        // Ordena população por fitness (melhor primeiro)
        population.sort((a, b) -> Double.compare(b.getFitness(), a.getFitness()));

        List<MainActivity.GeneticAgent> newPopulation = new ArrayList<>();

        // Elitismo - mantém os melhores
        for (int i = 0; i < ELITE_SIZE; i++) {
            newPopulation.add(new MainActivity.GeneticAgent(population.get(i).getGenome()));
        }

        // Gera o resto da população através de crossover e mutação
        while (newPopulation.size() < POPULATION_SIZE) {
            MainActivity.GeneticAgent parent1 = selectParent();
            MainActivity.GeneticAgent parent2 = selectParent();

            MainActivity.GeneticAgent child;
            if (random.nextDouble() < CROSSOVER_RATE) {
                child = crossover(parent1, parent2);
            } else {
                child = new MainActivity.GeneticAgent(parent1.getGenome());
            }

            if (random.nextDouble() < MUTATION_RATE) {
                mutate(child);
            }

            newPopulation.add(child);
        }

        population = newPopulation;
        generation++;

        // Reset fitness para nova geração
        for (MainActivity.GeneticAgent agent : population) {
            agent.resetFitness();
        }
    }

    private MainActivity.GeneticAgent selectParent() {
        // Seleção por torneio
        int tournamentSize = 5;
        MainActivity.GeneticAgent best = null;
        double bestFitness = Double.NEGATIVE_INFINITY;

        for (int i = 0; i < tournamentSize; i++) {
            MainActivity.GeneticAgent candidate = population.get(random.nextInt(population.size()));
            if (candidate.getFitness() > bestFitness) {
                best = candidate;
                bestFitness = candidate.getFitness();
            }
        }

        return best;
    }

    private MainActivity.GeneticAgent crossover(MainActivity.GeneticAgent parent1, MainActivity.GeneticAgent parent2) {
        double[] genome1 = parent1.getGenome();
        double[] genome2 = parent2.getGenome();
        double[] childGenome = new double[genome1.length];

        // Crossover uniforme
        for (int i = 0; i < childGenome.length; i++) {
            if (random.nextBoolean()) {
                childGenome[i] = genome1[i];
            } else {
                childGenome[i] = genome2[i];
            }
        }

        return new MainActivity.GeneticAgent(childGenome);
    }

    private void mutate(MainActivity.GeneticAgent agent) {
        double[] genome = agent.getGenome();
        for (int i = 0; i < genome.length; i++) {
            if (random.nextDouble() < MUTATION_RATE) {
                // Mutação gaussiana
                genome[i] += random.nextGaussian() * 0.1;
            }
        }
    }

    public int getGeneration() {
        return generation;
    }

    public double getAverageFitness() {
        return population.stream()
                .mapToDouble(MainActivity.GeneticAgent::getFitness)
                .average()
                .orElse(0.0);
    }

    public double getBestFitness() {
        return population.stream()
                .mapToDouble(MainActivity.GeneticAgent::getFitness)
                .max()
                .orElse(0.0);
    }
}
