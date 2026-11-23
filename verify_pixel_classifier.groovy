/*
 * Calculate pixel-level classifier accuracy against ground-truth and evaluation annotations.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project containing the required ground-truth and evaluation classes, and optional prediction class.
 *
 * Before running:
 *   - Set the metadata filter, classifier name, target class, optional prediction class, evaluation class, F1c ratio, and console-output option.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Calculates TP/FP/FN/TN and appends per-image metrics to CSV; stops if evaluation annotations are absent or the existing CSV header differs.
 */

// === PARAMETERS ===
// Filter by inputs
def metadata_key = null
def metadata_key_value_match = null

// Pixel classifier applied to the image
def pixelClassifierName = "<pixel_classifier_name>"

// Positive class used by the ground-truth annotations
def targetClassName = "<target_class_name>"

// Set to a detection class name to filter predictions, or null to use all detections.
def predictionClassName = null

// Only evaluate pixels inside annotations with this class name
def evaluationAnnotationClassName = "<evaluation_annotation_class_name>"

// Reference positive-pixel ratio used for calibrated F1 (F1c)
def F1c_reference_ratio = 0.5d

// Print the confusion matrix and accuracy metrics in the console
def print_accuracy_to_console = false

// === FUNCTIONS ===
// Check whether a pixel center falls inside any ROI in a collection.
def isInsideAny = { rois, double x, double y ->
    for (def roi : rois) {
        if (roi.contains(x, y))
            return true
    }
    return false
}

// Escape a field for CSV output.
def csvEscape = { value ->
    def text = value == null ? "" : value.toString()
    return '"' + text.replace('"', '""') + '"'
}

// === IMAGE INFO ===
def imageName = getCurrentServer().getMetadata().getName()
println "Processing: " + imageName

// Below gets the metadata value from the specified metadata key.
def entry = getProjectEntry()
def metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

if (metadata_key_value == metadata_key_value_match) {
    def annotations = getAnnotationObjects().findAll { !it.isLocked() }
    def evaluationRois = getAnnotationObjects().findAll { annotation ->
        def pathClass = annotation.getPathClass()
        def className = pathClass == null ? null : pathClass.getName()
        className == evaluationAnnotationClassName
    }.collect { it.getROI() }.findAll { it != null }
    def detections = getDetectionObjects()

    if (evaluationRois.isEmpty()) {
        throw new Exception("No annotations found for evaluation class '" + evaluationAnnotationClassName + "'.")
    }

    def groundTruthRois = annotations.findAll { annotation ->
        def pathClass = annotation.getPathClass()
        def className = pathClass == null ? null : pathClass.getName()
        className == targetClassName
    }.collect { it.getROI() }.findAll { it != null }

    def predictionRois = detections.findAll { detection ->
        if (predictionClassName == null)
            return true
        def pathClass = detection.getPathClass()
        def className = pathClass == null ? null : pathClass.getName()
        className == predictionClassName
    }.collect { it.getROI() }.findAll { it != null }

    println "Ground-truth regions: " + groundTruthRois.size()
    println "Evaluation regions (${evaluationAnnotationClassName}): " + evaluationRois.size()
    println "Prediction regions (${predictionClassName == null ? 'all detection classes' : predictionClassName}): " + predictionRois.size()

    if (groundTruthRois.isEmpty()) {
        println "Warning: no unlocked ground-truth annotations found for class '" + targetClassName + "'."
    }

    // Sample evaluation-region bounds at pixel centers.
    def server = getCurrentServer()
    int width = server.getWidth()
    int height = server.getHeight()
    long tp = 0L
    long fp = 0L
    long fn = 0L
    long evaluatedPixels = 0L

    double minX = Double.POSITIVE_INFINITY
    double minY = Double.POSITIVE_INFINITY
    double maxX = Double.NEGATIVE_INFINITY
    double maxY = Double.NEGATIVE_INFINITY
    evaluationRois.each { roi ->
        minX = Math.min(minX, roi.getBoundsX())
        minY = Math.min(minY, roi.getBoundsY())
        maxX = Math.max(maxX, roi.getBoundsX() + roi.getBoundsWidth())
        maxY = Math.max(maxY, roi.getBoundsY() + roi.getBoundsHeight())
    }

    int startX = Math.max(0, (int)Math.floor(minX))
    int startY = Math.max(0, (int)Math.floor(minY))
    int endX = Math.min(width, (int)Math.ceil(maxX))
    int endY = Math.min(height, (int)Math.ceil(maxY))

    println "Calculating pixel-level confusion matrix for ${width} x ${height} pixels..."
    for (int y = startY; y < endY; y++) {
        double centerY = y + 0.5d
        for (int x = startX; x < endX; x++) {
            double centerX = x + 0.5d

            if (!isInsideAny(evaluationRois, centerX, centerY))
                continue

            evaluatedPixels++
            boolean groundTruthPositive = isInsideAny(groundTruthRois, centerX, centerY)
            boolean predictionPositive = isInsideAny(predictionRois, centerX, centerY)

            if (groundTruthPositive && predictionPositive)
                tp++
            else if (predictionPositive)
                fp++
            else if (groundTruthPositive)
                fn++
        }
    }

    long tn = evaluatedPixels - tp - fp - fn
    double precision = tp + fp == 0 ? 0.0d : tp / (double)(tp + fp)
    double recall = tp + fn == 0 ? 0.0d : tp / (double)(tp + fn)
    double specificity = tn + fp == 0 ? 0.0d : tn / (double)(tn + fp)
    double f1 = precision + recall == 0.0d ? 0.0d :
            2.0d * precision * recall / (precision + recall)
    double positivePixelRatio = evaluatedPixels == 0L ? 0.0d :
            (tp + fn) / (double)evaluatedPixels
    double calibration = F1c_reference_ratio * (1.0d - positivePixelRatio) == 0.0d ? 0.0d :
            positivePixelRatio * (1.0d - F1c_reference_ratio) /
            (F1c_reference_ratio * (1.0d - positivePixelRatio))
    double calibratedPrecision = tp + calibration * fp == 0.0d ? 0.0d :
            tp / (tp + calibration * fp)
    double f1c = calibratedPrecision + recall == 0.0d ? 0.0d :
            2.0d * calibratedPrecision * recall / (calibratedPrecision + recall)

    if (print_accuracy_to_console) {
        println ""
        println "==================== Confusion Matrix ===================="
        println "TP                  = ${tp}"
        println "FP                  = ${fp}"
        println "FN                  = ${fn}"
        println "TN                  = ${tn}"
        println "Evaluated pixels    = ${evaluatedPixels}"
        println "================== Accuracy Statistics ==================="
        println "Precision           : ${String.format('%.4f', precision)}"
        println "Recall              : ${String.format('%.4f', recall)}"
        println "Specificity         : ${String.format('%.4f', specificity)}"
        println "F1                  : ${String.format('%.4f', f1)}"
        println "Positive pixel ratio: ${String.format('%.4f', positivePixelRatio)}"
        println "F1c reference ratio : ${String.format('%.4f', F1c_reference_ratio)}"
        println "Calibrated precision: ${String.format('%.4f', calibratedPrecision)}"
        println "F1c                 : ${String.format('%.4f', f1c)}"
    }

    println "F1: ${String.format('%.4f', f1)}"
    println "F1c: ${String.format('%.4f', f1c)}"

    // === SAVE RESULTS ===
    println "Saving results to CSV file..."
    def columns = [
        "Image Name", "Pixel Classifier", "Ground-Truth Class", "Prediction Class",
        "Evaluation Annotation Class",
        "Width", "Height", "Evaluated Pixels",
        "TP", "FP", "FN", "TN", "Precision", "Recall",
        "Specificity", "F1", "Positive Pixel Ratio", "F1c Reference Ratio",
        "Calibrated Precision", "F1c"
    ]
    def values = [
        imageName, pixelClassifierName, targetClassName,
        predictionClassName == null ? "all detection classes" : predictionClassName,
        evaluationAnnotationClassName,
        width, height, evaluatedPixels,
        tp, fp, fn, tn, precision, recall, specificity, f1,
        positivePixelRatio, F1c_reference_ratio, calibratedPrecision, f1c
    ]
    def projectDir = getProject().getBaseDirectory()
    def resultsFile = new File(projectDir, "pixel_classifier_accuracy_by_annotation_class_independent_f1c.csv")
    def expectedHeader = columns.collect { csvEscape(it) }.join(",")

    if (!resultsFile.exists()) {
        resultsFile.withWriter { writer ->
            writer.writeLine(expectedHeader)
        }
    } else if (resultsFile.length() == 0 || resultsFile.readLines().first() != expectedHeader) {
        throw new IOException("CSV header in '${resultsFile.getAbsolutePath()}' is missing or does not match the expected format.")
    }

    resultsFile.withWriterAppend { writer ->
        writer.writeLine(values.collect { csvEscape(it) }.join(","))
    }
} else {
    println "Non-matching metadata key value."
    println "Skipped."
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()