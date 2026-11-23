/*
 * Compare detection classifications with ground-truth annotations and calculate object-level accuracy.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project with the classifier, detections, and target and ignore annotations.
 *
 * Before running:
 *   - Set the metadata filter, classifier name, target and ignore classes, F1c ratio, and console-output option.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Prints counts and metrics and appends results to object_classifier_accuracy.csv in the project directory; detection centroids are matched to ground truth.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// Object classifier applied to the image
def objectClassifierName = "<object_classifier_name>"

// Positive class used by the object classifier and ground-truth annotations
def targetClassName = "<target_class_name>"
def ignoreClassName = "Ignore*"

// Reference ratio for F1c calculation
F1c_reference_ratio = 0.5 //for F1c reference ratio

// Print accuracy metrics in the console
print_accuracy_to_console = false

// === IMAGE INFO ===
// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Below gets the metadata value from the specified metadata key.
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on meatadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {
    def annotations = getAnnotationObjects().findAll { !it.isLocked() }
    def detections = getDetectionObjects()

    // === BASIC COUNTS ===
    int totalCount = annotations.size()

    int positiveCount = annotations.findAll { annotation ->
        def annotationClass = annotation.getPathClass()
        def annotationClassName = annotationClass == null ? null : annotationClass.getName()
        annotationClassName == targetClassName
    }.size()

    int negativeCount = annotations.findAll { annotation ->
        def annotationClass = annotation.getPathClass()
        def annotationClassName = annotationClass == null ? null : annotationClass.getName()
        annotationClassName == null
    }.size()

    if (print_accuracy_to_console) {
        println "Total annotations: " + totalCount
        println "Positive annotations: " + positiveCount
        println "Negative annotations: " + negativeCount
    }

    // === CONFUSION MATRIX ===
    println "Calculating confusion matrix..."
    int tp = 0
    int tn = 0
    int fp = 0
    int fn = 0
    int unmatched = 0
    int ambiguous = 0

    detections.each { detection ->
        def roi = detection.getROI()
        def detectionClass = detection.getPathClass()
        def detectionClassName = detectionClass == null ? null : detectionClass.getName()

        // Treat the annotation containing the detection centroid as its ground-truth label.
        def matchingClassNames = annotations.findAll { annotation ->
            def annotationRoi = annotation.getROI()
            annotationRoi != null && annotationRoi.contains(roi.getCentroidX(), roi.getCentroidY())
        }.collect { annotation ->
            def annotationClass = annotation.getPathClass()
            annotationClass == null ? null : annotationClass.getName()
        }.findAll { className ->
            className == targetClassName || className == ignoreClassName
        }.unique()

        if (matchingClassNames.isEmpty()) {
            unmatched++
        } else if (matchingClassNames.size() > 1) {
            ambiguous++
        } else {
            def annotationClassName = matchingClassNames[0]
            if (detectionClassName == targetClassName && annotationClassName == targetClassName) {
                tp++
            } else if (detectionClassName == null && annotationClassName == ignoreClassName) {
                tn++
            } else if (detectionClassName == targetClassName && annotationClassName == ignoreClassName) {
                fp++
            } else if (detectionClassName == null && annotationClassName == targetClassName) {
                fn++
            } else {
                unmatched++
            }
        }
    }

    if (print_accuracy_to_console) {
        println "Target class: " + targetClassName
        println "True Positives (TP): " + tp
        println "True Negatives (TN): " + tn
        println "False Positives (FP): " + fp
        println "False Negatives (FN): " + fn
    }
    
    if (unmatched > 0) {
        println "Unmatched detections: " + unmatched
    }

    if (ambiguous > 0) {
        println "Ambiguous detections: " + ambiguous
    }

    // === ACCURACY METRICS ===
    println "Calculating accuracy metrics..."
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

    // === PRINT RESULTS ===
    if (print_accuracy_to_console) {
        println ""
        println "==================== Confusion Matrix ===================="
        println "TP                  = ${tp}"
        println "FP                  = ${fp}"
        println "FN                  = ${fn}"
        println "TN                  = ${tn}"

        println "================== Accuracy Statistics ==================="
        println "Precision           : ${String.format('%.4f', precision)}"
        println "Recall              : ${String.format('%.4f', recall)}"
        println "Specificity         : ${String.format('%.4f', specificity)}"
        println "F1                  : ${String.format('%.4f', f1)}"
        println "F1c                 : ${String.format('%.4f', f1c)}"
        println "Youden J            : ${String.format('%.4f', youdenJ)}"
    }

    // === SAVE RESULTS ===
    println "Saving results to CSV file..."
    def results = [
        "Image Name" : getCurrentServer().getMetadata().getName(),
        "Object Classifier" : objectClassifierName,
        "Target Class" : targetClassName,
        "TP" : tp,
        "FP" : fp,
        "FN" : fn,
        "TN" : tn,
        "Precision" : precision,
        "Recall" : recall,
        "Specificity" : specificity,
        "F1" : f1,
        "F1c" : f1c,
        "Youden J" : youdenJ
    ]
    // Save results to a CSV file in the project directory
    def projectDir = getProject().getBaseDirectory()
    // Check if the file exists, if not create it and write the header
    def resultsFile = new File(projectDir, "object_classifier_accuracy.csv")
    if (!resultsFile.exists()) {
        resultsFile.createNewFile()
        resultsFile.withWriter { writer ->
            writer.writeLine("Image Name,Object Classifier,Target Class,TP,FP,FN,TN,Precision,Recall,Specificity,F1,F1c,Youden J")
        }
        // Append to the existing file
        resultsFile.withWriterAppend { writer ->
            writer.writeLine("${results['Image Name']},${results['Object Classifier']},${results['Target Class']},${results['TP']},${results['FP']},${results['FN']},${results['TN']},${results['Precision']},${results['Recall']},${results['Specificity']},${results['F1']},${results['F1c']},${results['Youden J']}")
        }
    } else {
        // File exists, check if the header is present
        def header = resultsFile.readLines().first()
        if (header != "Image Name,Object Classifier,Target Class,TP,FP,FN,TN,Precision,Recall,Specificity,F1,F1c,Youden J") {
            // Header is missing or incorrect, rewrite the file with the correct header
            println "Header is missing or incorrect. Rewriting the file with the correct header."
            resultsFile.delete()
            resultsFile.createNewFile()
            resultsFile.withWriter { writer ->
                writer.writeLine("Image Name,Object Classifier,Target Class,TP,FP,FN,TN,Precision,Recall,Specificity,F1,F1c,Youden J")
            }
        }
        // Append to the existing file
        resultsFile.withWriterAppend { writer ->
            writer.writeLine("${results['Image Name']},${results['Object Classifier']},${results['Target Class']},${results['TP']},${results['FP']},${results['FN']},${results['TN']},${results['Precision']},${results['Recall']},${results['Specificity']},${results['F1']},${results['F1c']},${results['Youden J']}")
        }
    }
} else {
    println "Non-matching metadata key value."
    println "Skipped." 
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()