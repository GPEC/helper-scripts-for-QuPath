/*
 * Find an optimal threshold for one detection measurement using curated ground-truth classes.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project containing the named images, measurement, positive ground-truth class, and positive and negative detections.
 *
 * Before running:
 *   - Set image names, target class, measurement name, threshold direction, optimization metric, and F1c ratio.
 *
 * Run:
 *   Run from QuPath's Script Editor.
 *
 * Effects:
 *   Prints ROC/PR summaries, confusion matrices, top thresholds, and the best threshold; does not alter classes or save a classifier.
 */

// === PARAMETERS ===
// Images to use as ground truth training data
def imageNames = [
    '<qupath_project_image_name_1>',
    '<qupath_project_image_name_2>',
]

// Ground-truth positive class
def targetClassName = "<ground_truth_positive_class_name>"

// Measurement used for thresholding
def measurementName = "<measurement_name>"

// Threshold direction
// ">=" = high values are positive
// "<=" = low values are positive
def thresholdDirection = ">="

// Optimization criterion
def optimizationMetric = "YoudenJ" // Options: "Recall", "Precision", "F1", "F1c" "YoudenJ"
F1c_reference_ratio = 0.5 //for F1c reference ratio

// === LIBRARIES ===
import qupath.lib.objects.PathDetectionObject
import qupath.lib.objects.classes.PathClass

// === VALIDATE IMAGE LIST ===
def project = getProject()
def foundImages = [] as Set

for (entry in project.getImageList()) { 
    if (!imageNames.contains(entry.getImageName()))
        continue
        foundImages << entry.getImageName()
    }
    def missing = imageNames.findAll {
        !foundImages.contains(it)
    }
    if (!missing.isEmpty()) {
        println ""
        println "WARNING: The following images were not found:"
        missing.each {
            println " ${it}"
    }
}

// === COLLECT MEASUREMENTS & LABELS ===
def measurements = []
def labels = []

println "Collecting detections..."

for (entry in project.getImageList()) {
    if (!imageNames.contains(entry.getImageName()))
        continue
    
    println "Processing ${entry.getImageName()}"
    def imageData = entry.readImageData()
    def hierarchy = imageData.getHierarchy()
    def detections = hierarchy.getDetectionObjects()
    
    for (det in detections) {
        double value =
            det.getMeasurementList().get(measurementName)
        if (Double.isNaN(value))
            continue
            
        boolean positive =
            det.getPathClass()?.toString() == targetClassName
        
        measurements << value
        labels << positive
        
    }
}

println ""
println "Collected ${measurements.size()} detections"

// === BASIC COUNTS ===

int positiveCount = labels.count { it }
if (positiveCount == 0) {
    throw new IllegalArgumentException(
        "positiveCount is zero. Cannot continue."
    )
}
int negativeCount = labels.count { !it }
if (negativeCount == 0) {
    throw new IllegalArgumentException(
        "negativeCount is zero. Cannot continue."
    )
}

// === POSITIVE / NEGATIVE DISTRIBUTIONS ===
def posVals = []
def negVals = []

for (int i = 0; i < measurements.size(); i++) {
    if (labels[i])
        posVals << measurements[i]
    else
        negVals << measurements[i]
}

// === FIND OPTIMAL THRESHOLD ===
def thresholds = measurements.unique().sort()

double bestThreshold = Double.NaN
double bestScore = -Double.NaN

double bestPrecision = 0
double bestRecall = 0
double bestSpecificity = 0
double bestF1 = 0
double bestYoudenJ = 0

int bestTP = 0
int bestFP = 0
int bestFN = 0
int bestTN = 0

def results = []

println ""
println "Evaluating thresholds..."

for (threshold in thresholds) {

    int tp = 0
    int fp = 0
    int fn = 0
    int tn = 0

    for (int i = 0; i < measurements.size(); i++) {

        // Positive if measurement exceeds threshold
        boolean predicted = measurements[i] >= threshold

        boolean actual = labels[i]

        if (predicted && actual)
            tp++

        else if (predicted && !actual)
            fp++

        else if (!predicted && actual)
            fn++
            
        else if (!predicted && !actual)
            tn++
    }

    // Metrics

    double precision =
            tp + fp == 0 ?
                    0 :
                    tp / (double)(tp + fp)

    double recall =
            tp + fn == 0 ?
                    0 :
                    tp / (double)(tp + fn)

    double specificity =
            tn + fp == 0 ?
                    0 :
                    tn / (double)(tn + fp)

    double f1 =
            precision + recall == 0 ?
                    0 :
                    2.0 * precision * recall /
                    (precision + recall)

    double positive_class_ratio =
            positiveCount + negativeCount == 0 ?
                    0 :
                    positiveCount / 
                    (positiveCount + negativeCount)

    double calib = 
            F1c_reference_ratio * ( 1 - positive_class_ratio) == 0 ?
                    0 : 
                    positive_class_ratio * ( 1 - F1c_reference_ratio) /
                    (F1c_reference_ratio * ( 1 - positive_class_ratio))
    
    double precision_c =
            tp + calib * fp == 0 ?
                    0 :
                    tp / (tp + calib * fp)
               
    double f1c =
            precision_c + recall == 0 ?
                    0 :
                    2.0 * precision_c * recall /
                    (precision_c + recall)

    double youdenJ =
            recall + specificity - 1.0

    // Optimization metric

    double score

    switch (optimizationMetric) {

        case "Recall":
            score = recall
            break

        case "Precision":
            score = precision
            break

        case "F1":
            score = f1
            break
        
        case "F1c":
            score = f1c
            break

        case "YoudenJ":
            score = youdenJ
            break

        default:
            throw new Exception(
                    "Unknown optimization metric: ${optimizationMetric}"
            )
    }

    results << [
            threshold: threshold,
            score: score,
            precision: precision,
            recall: recall,
            specificity: specificity,
            f1: f1,
            f1c: f1c,
            youdenJ: youdenJ,
            tp: tp,
            fp: fp,
            fn: fn,
            tn: tn
    ]

    if (score > bestScore) {
        bestScore = score
        bestThreshold = threshold

        bestPrecision = precision
        bestRecall = recall
        bestSpecificity = specificity
        bestF1 = f1
        bestF1c = f1c
        bestYoudenJ = youdenJ

        bestTP = tp
        bestFP = fp
        bestFN = fn
        bestTN = tn
    }
}

// === TOP THRESHOLDS ===
results.sort { -it.score }

println "=============================================================="
println "Top 20 thresholds (${optimizationMetric})"
println "=============================================================="

results.take(20).each {

    println String.format(
            "Threshold=%8.1f  Score=%6.4f  Prec=%6.4f  Rec=%6.4f  Spec=%6.4f  F1=%6.4f  F1c=%6.4f  J=%6.4f",
            it.threshold,
            it.score,
            it.precision,
            it.recall,
            it.specificity,
            it.f1,
            it.f1c,
            it.youdenJ
    )
}

// === ROC AUC ===

def pairs = (0..<measurements.size()).collect {
    [score: measurements[it], label: labels[it]]
}

pairs.sort { -it.score }

int totalPos = positiveCount
int totalNeg = negativeCount

int tp = 0
int fp = 0

double prevTPR = 0
double prevFPR = 0
double rocAUC = 0

for (p in pairs) {

    if (p.label)
        tp++
    else
        fp++

    double tpr =
            totalPos == 0 ? 0 :
                    tp / (double)totalPos

    double fpr =
            totalNeg == 0 ? 0 :
                    fp / (double)totalNeg

    rocAUC +=
            (fpr - prevFPR) *
                    (tpr + prevTPR) / 2.0

    prevTPR = tpr
    prevFPR = fpr
}

// === PR AUC ===

tp = 0
fp = 0

double prevRecall = 0
double prevPrecision = 1

double prAUC = 0

for (p in pairs) {

    if (p.label)
        tp++
    else
        fp++

    double recall =
            totalPos == 0 ? 0 :
                    tp / (double)totalPos

    double precision =
            tp + fp == 0 ? 0 :
                    tp / (double)(tp + fp)

    prAUC +=
            (recall - prevRecall) *
                    (precision + prevPrecision) / 2.0

    prevRecall = recall
    prevPrecision = precision
}

// === SUMMARY ===

println ""
println "=========================================================="
println "                Threshold Optimisation Summary"
println "=========================================================="

println "==================== Input Parameters ===================="
println "Target class        : ${targetClassName}"
println "Measurement         : ${measurementName}"
println "Direction           : ${thresholdDirection}"
println "Optimisation metric : ${optimizationMetric}"

println ""
println "Images used         : ${foundImages.size()}"
println "Total detections    : ${measurements.size()}"
println "Positive labels     : ${positiveCount}"
println "Negative labels     : ${negativeCount}"

println ""
println "============== Positive/Negative Statistics =============="
println "Positive labels     = ${positiveCount}"
println "Negative labels     = ${negativeCount}"
println ""
println "Measurement min     = ${measurements.min()}"
println "Measurement max     = ${measurements.max()}"

println ""
println "ROC AUC             : ${String.format('%.4f', rocAUC)}"
println "PR AUC              : ${String.format('%.4f', prAUC)}"

println ""
println "==================== Confusion Matrix ===================="
println "TP                  = ${bestTP}"
println "FP                  = ${bestFP}"
println "FN                  = ${bestFN}"
println "TN                  = ${bestTN}"

println "================== Accuracy Statistics ==================="
println "Precision           : ${String.format('%.4f', bestPrecision)}"
println "Recall              : ${String.format('%.4f', bestRecall)}"
println "Specificity         : ${String.format('%.4f', bestSpecificity)}"
println "F1                  : ${String.format('%.4f', bestF1)}"
println "F1c                 : ${String.format('%.4f', bestF1c)}"
println "Youden J            : ${String.format('%.4f', bestYoudenJ)}"

println "=================== Optimal Threshold ==================="
println "Best score          : ${String.format('%.4f', bestScore)}"
println "Best threshold      : ${String.format('%.4f', bestThreshold)}"