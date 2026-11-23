/*
 * Run the Intensity Features plugin on matching annotations.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - The required Intensity Features plugin/API and an open project.
 *
 * Before running:
 *   - Set the metadata filter, annotation class, pixel size, region, tile size, feature flags, Haralick parameters, and channel flags in the plugin JSON.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Adds intensity and texture measurements to matching annotations.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// relevant annotation classes
def annotationClassName = "<annotation_class_name>"

// Intensity Features Plugin inputs
def pixelSizeMicronsParameter = 0.325
def regionParameter = "ROI"
def tileSizeMicrons = 25.0
// change number of channels and channel index to measure directly in MEASURE
def doMeanParameter = true
def doStdDevParameter = true
def doMinMaxParameter = true
def doMedianParameter = true
def doHaralickParameter = false
def haralickMinParameter = "NaN"
def haralickMaxParameter = "NaN"
def haralickDistanceParameter = 1
def haralickBinsParameter = 32


// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Below gets the metadata value from the specified metadata key.
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on meatadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {
    // === SELECT ANNOTATIONS ===
    def toSelect = getAnnotationObjects().findAll {
        it.getPathClass()?.getName() == annotationClassName
    }
    removeSelectedObjects()
    selectObjects(toSelect)
    println "Selected " + toSelect.size() + " annotations of class '" + annotationClassName + "'"
    
    // === MEASURE ===
    runPlugin('qupath.lib.algorithms.IntensityFeaturesPlugin','{"pixelSizeMicrons":' + pixelSizeMicronsParameter + ',"region":' + regionParameter + ',"tileSizeMicrons":'+ tileSizeMicrons +',"channel1":false,"channel2":true,"channel3":false,"doMean":' + doMeanParameter + ',"doStdDev":' + doStdDevParameter + ',"doMinMax":' + doMinMaxParameter + ',"doMedian":' + doMedianParameter + ',"doHaralick":' + doHaralickParameter + ',"haralickMin":' + haralickMinParameter + ',"haralickMax":' + haralickMaxParameter + ',"haralickDistance":' + haralickDistanceParameter + ',"haralickBins":' + haralickDistanceParameter + '}')

} else {
    println "Non-matching metadata key value."
    println "Skipped." 
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()
