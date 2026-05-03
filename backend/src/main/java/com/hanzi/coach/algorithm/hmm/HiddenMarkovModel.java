package com.hanzi.coach.algorithm.hmm;

import com.hanzi.coach.model.StrokeDirection;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.*;

@Slf4j
@Component
public class HiddenMarkovModel {
    
    private static final double EPS = 1e-10;
    
    private int numStates;
    private int numObservations;
    
    private double[] initialProb;
    private double[][] transitionProb;
    private double[][] emissionProb;
    
    private Map<StrokeDirection, Integer> observationMap;
    private Map<Integer, StrokeDirection> inverseObservationMap;
    
    private boolean trained = false;
    
    public HiddenMarkovModel() {
        this.observationMap = new HashMap<>();
        this.inverseObservationMap = new HashMap<>();
        
        int index = 0;
        for (StrokeDirection dir : StrokeDirection.values()) {
            observationMap.put(dir, index);
            inverseObservationMap.put(index, dir);
            index++;
        }
        this.numObservations = observationMap.size();
    }
    
    public void initialize(int numStates) {
        this.numStates = numStates;
        
        initialProb = new double[numStates];
        transitionProb = new double[numStates][numStates];
        emissionProb = new double[numStates][numObservations];
        
        for (int i = 0; i < numStates; i++) {
            initialProb[i] = 1.0 / numStates;
            for (int j = 0; j < numStates; j++) {
                transitionProb[i][j] = 1.0 / numStates;
            }
            for (int k = 0; k < numObservations; k++) {
                emissionProb[i][k] = 1.0 / numObservations;
            }
        }
        
        trained = false;
    }
    
    public void initializeWithTemplate(List<StrokeDirection> templateSequence) {
        this.numStates = templateSequence.size();
        
        initialProb = new double[numStates];
        transitionProb = new double[numStates][numStates];
        emissionProb = new double[numStates][numObservations];
        
        for (int i = 0; i < numStates; i++) {
            initialProb[i] = (i == 0) ? 0.8 : 0.2 / (numStates - 1);
            
            for (int j = 0; j < numStates; j++) {
                if (j == i + 1) {
                    transitionProb[i][j] = 0.7;
                } else if (j == i) {
                    transitionProb[i][j] = 0.2;
                } else {
                    transitionProb[i][j] = 0.1 / Math.max(1, numStates - 2);
                }
            }
            
            StrokeDirection templateDir = templateSequence.get(i);
            int templateObs = observationMap.getOrDefault(templateDir, 0);
            
            for (int k = 0; k < numObservations; k++) {
                StrokeDirection actualDir = inverseObservationMap.get(k);
                double similarity = templateDir.similarityTo(actualDir);
                emissionProb[i][k] = 0.5 + 0.5 * similarity;
            }
            
            normalize(emissionProb[i]);
        }
        
        trained = true;
        log.info("HMM initialized with {} states from template sequence of length {}", numStates, templateSequence.size());
    }
    
    public void train(List<List<StrokeDirection>> sequences, int maxIterations) {
        if (sequences == null || sequences.isEmpty()) {
            throw new IllegalArgumentException("Training sequences cannot be empty");
        }
        
        if (initialProb == null) {
            initialize(5);
        }
        
        List<List<Integer>> observationSequences = new ArrayList<>();
        for (List<StrokeDirection> seq : sequences) {
            List<Integer> obsSeq = new ArrayList<>();
            for (StrokeDirection dir : seq) {
                obsSeq.add(observationMap.getOrDefault(dir, 0));
            }
            observationSequences.add(obsSeq);
        }
        
        double prevLogProb = Double.NEGATIVE_INFINITY;
        
        for (int iteration = 0; iteration < maxIterations; iteration++) {
            double logProb = 0.0;
            
            double[] newInitialProb = new double[numStates];
            double[][] newTransitionProb = new double[numStates][numStates];
            double[][] newEmissionProb = new double[numStates][numObservations];
            
            double[] transNumerator = new double[numStates];
            double[] transDenominator = new double[numStates];
            double[] emitNumerator = new double[numObservations];
            double[] emitDenominator = new double[numStates];
            
            for (List<Integer> obsSeq : observationSequences) {
                int T = obsSeq.size();
                
                double[][] forward = forward(obsSeq);
                double[][] backward = backward(obsSeq);
                double[][][] gamma = computeGamma(obsSeq, forward, backward);
                
                double seqLogProb = computeLogProb(forward, T);
                logProb += seqLogProb;
                
                for (int i = 0; i < numStates; i++) {
                    newInitialProb[i] += gamma[0][i][0];
                    
                    for (int t = 0; t < T - 1; t++) {
                        for (int j = 0; j < numStates; j++) {
                            newTransitionProb[i][j] += gamma[t][i][j];
                            transNumerator[i] += gamma[t][i][j];
                        }
                    }
                    
                    for (int t = 0; t < T; t++) {
                        double stateProb = 0.0;
                        for (int j = 0; j < numStates; j++) {
                            stateProb += gamma[t][i][j];
                        }
                        
                        int obs = obsSeq.get(t);
                        newEmissionProb[i][obs] += stateProb;
                        emitDenominator[i] += stateProb;
                    }
                }
            }
            
            normalize(newInitialProb);
            for (int i = 0; i < numStates; i++) {
                normalize(newTransitionProb[i]);
                normalize(newEmissionProb[i]);
            }
            
            initialProb = newInitialProb;
            transitionProb = newTransitionProb;
            emissionProb = newEmissionProb;
            
            if (iteration > 0 && Math.abs(logProb - prevLogProb) < EPS) {
                log.info("HMM training converged at iteration {}", iteration);
                break;
            }
            prevLogProb = logProb;
            
            if (iteration % 10 == 0) {
                log.debug("HMM training iteration {}, log probability: {}", iteration, logProb);
            }
        }
        
        trained = true;
        log.info("HMM training completed with {} sequences", sequences.size());
    }
    
    public HMMResult evaluate(List<StrokeDirection> observationSequence) {
        if (!trained) {
            log.warn("HMM not trained, returning default result");
            return HMMResult.builder()
                    .logProbability(Double.NEGATIVE_INFINITY)
                    .confidence(0.0)
                    .mostLikelyStates(new ArrayList<>())
                    .build();
        }
        
        List<Integer> obsSeq = new ArrayList<>();
        for (StrokeDirection dir : observationSequence) {
            obsSeq.add(observationMap.getOrDefault(dir, 0));
        }
        
        int T = obsSeq.size();
        double[][] forward = forward(obsSeq);
        double logProb = computeLogProb(forward, T);
        
        List<Integer> viterbiPath = viterbi(obsSeq);
        
        double confidence = computeConfidence(logProb, T);
        
        return HMMResult.builder()
                .logProbability(logProb)
                .confidence(confidence)
                .mostLikelyStates(viterbiPath)
                .build();
    }
    
    public List<Integer> detectStrokeOrder(List<StrokeDirection> userSequence, List<StrokeDirection> templateSequence) {
        int numTemplate = templateSequence.size();
        int numUser = userSequence.size();
        
        double[][] costMatrix = new double[numUser + 1][numTemplate + 1];
        int[][] backtrack = new int[numUser + 1][numTemplate + 1];
        
        for (int i = 0; i <= numUser; i++) {
            costMatrix[i][0] = i * 1.0;
            backtrack[i][0] = 1;
        }
        for (int j = 0; j <= numTemplate; j++) {
            costMatrix[0][j] = j * 1.0;
            backtrack[0][j] = 2;
        }
        backtrack[0][0] = 0;
        
        for (int i = 1; i <= numUser; i++) {
            for (int j = 1; j <= numTemplate; j++) {
                StrokeDirection userDir = userSequence.get(i - 1);
                StrokeDirection templateDir = templateSequence.get(j - 1);
                
                double matchCost = 1.0 - userDir.similarityTo(templateDir);
                
                double costDiag = costMatrix[i - 1][j - 1] + matchCost;
                double costUp = costMatrix[i - 1][j] + 0.5;
                double costLeft = costMatrix[i][j - 1] + 0.5;
                
                if (costDiag <= costUp && costDiag <= costLeft) {
                    costMatrix[i][j] = costDiag;
                    backtrack[i][j] = 0;
                } else if (costUp <= costLeft) {
                    costMatrix[i][j] = costUp;
                    backtrack[i][j] = 1;
                } else {
                    costMatrix[i][j] = costLeft;
                    backtrack[i][j] = 2;
                }
            }
        }
        
        List<Integer> alignment = new ArrayList<>();
        int i = numUser, j = numTemplate;
        
        while (i > 0 || j > 0) {
            int b = backtrack[i][j];
            if (b == 0) {
                alignment.add(0, j - 1);
                i--;
                j--;
            } else if (b == 1) {
                alignment.add(0, -1);
                i--;
            } else {
                j--;
            }
        }
        
        return alignment;
    }
    
    private double[][] forward(List<Integer> observations) {
        int T = observations.size();
        double[][] alpha = new double[T][numStates];
        
        for (int i = 0; i < numStates; i++) {
            alpha[0][i] = initialProb[i] * emissionProb[i][observations.get(0)];
        }
        
        for (int t = 1; t < T; t++) {
            for (int j = 0; j < numStates; j++) {
                double sum = 0.0;
                for (int i = 0; i < numStates; i++) {
                    sum += alpha[t - 1][i] * transitionProb[i][j];
                }
                alpha[t][j] = sum * emissionProb[j][observations.get(t)];
            }
        }
        
        return alpha;
    }
    
    private double[][] backward(List<Integer> observations) {
        int T = observations.size();
        double[][] beta = new double[T][numStates];
        
        for (int i = 0; i < numStates; i++) {
            beta[T - 1][i] = 1.0;
        }
        
        for (int t = T - 2; t >= 0; t--) {
            for (int i = 0; i < numStates; i++) {
                double sum = 0.0;
                for (int j = 0; j < numStates; j++) {
                    sum += transitionProb[i][j] * emissionProb[j][observations.get(t + 1)] * beta[t + 1][j];
                }
                beta[t][i] = sum;
            }
        }
        
        return beta;
    }
    
    private double[][][] computeGamma(List<Integer> observations, double[][] forward, double[][] backward) {
        int T = observations.size();
        double[][][] gamma = new double[T][numStates][numStates];
        
        for (int t = 0; t < T - 1; t++) {
            double total = 0.0;
            for (int i = 0; i < numStates; i++) {
                for (int j = 0; j < numStates; j++) {
                    gamma[t][i][j] = forward[t][i] * transitionProb[i][j] 
                            * emissionProb[j][observations.get(t + 1)] * backward[t + 1][j];
                    total += gamma[t][i][j];
                }
            }
            
            if (total > 0) {
                for (int i = 0; i < numStates; i++) {
                    for (int j = 0; j < numStates; j++) {
                        gamma[t][i][j] /= total;
                    }
                }
            }
        }
        
        return gamma;
    }
    
    private List<Integer> viterbi(List<Integer> observations) {
        int T = observations.size();
        double[][] delta = new double[T][numStates];
        int[][] psi = new int[T][numStates];
        
        for (int i = 0; i < numStates; i++) {
            delta[0][i] = Math.log(initialProb[i] + EPS) + Math.log(emissionProb[i][observations.get(0)] + EPS);
            psi[0][i] = 0;
        }
        
        for (int t = 1; t < T; t++) {
            for (int j = 0; j < numStates; j++) {
                double maxVal = Double.NEGATIVE_INFINITY;
                int maxIdx = 0;
                
                for (int i = 0; i < numStates; i++) {
                    double val = delta[t - 1][i] + Math.log(transitionProb[i][j] + EPS);
                    if (val > maxVal) {
                        maxVal = val;
                        maxIdx = i;
                    }
                }
                
                delta[t][j] = maxVal + Math.log(emissionProb[j][observations.get(t)] + EPS);
                psi[t][j] = maxIdx;
            }
        }
        
        List<Integer> path = new ArrayList<>();
        double maxVal = Double.NEGATIVE_INFINITY;
        int lastState = 0;
        
        for (int i = 0; i < numStates; i++) {
            if (delta[T - 1][i] > maxVal) {
                maxVal = delta[T - 1][i];
                lastState = i;
            }
        }
        
        path.add(lastState);
        for (int t = T - 1; t > 0; t--) {
            lastState = psi[t][lastState];
            path.add(0, lastState);
        }
        
        return path;
    }
    
    private double computeLogProb(double[][] forward, int T) {
        double sum = 0.0;
        for (int i = 0; i < numStates; i++) {
            sum += forward[T - 1][i];
        }
        return Math.log(sum + EPS);
    }
    
    private double computeConfidence(double logProb, int sequenceLength) {
        if (sequenceLength == 0) return 0.0;
        
        double avgLogProb = logProb / sequenceLength;
        double normalized = (avgLogProb + 20) / 20;
        return Math.max(0.0, Math.min(1.0, normalized));
    }
    
    private void normalize(double[] array) {
        double sum = 0.0;
        for (double v : array) {
            sum += v;
        }
        if (sum > 0) {
            for (int i = 0; i < array.length; i++) {
                array[i] /= sum;
            }
        }
    }
    
    public boolean isTrained() {
        return trained;
    }
    
    public int getNumStates() {
        return numStates;
    }
}
