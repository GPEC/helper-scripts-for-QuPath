/*
 * Create threshold annotations from the density map named after the current image.
 *
 * Requirements:
 *   - Uses APIs available in QuPath v0.7.0.
 *   - An open project with a saved density map named after the current image.
 *
 * Before running:
 *   - Set the metadata filter, densityThreshold, minimumSampleCount, and densityMapMetric.
 *
 * Run:
 *   Run from QuPath's Script Editor with the target project and image open.
 *
 * Effects:
 *   Creates annotations where density channel 0 exceeds densityThreshold and count channel 1
 *   is at least minimumSampleCount. Existing annotations are not removed; rerunning may create duplicates.
 */

// === PARAMETERS ===
// Set both to null to process all images; otherwise only an exact metadata-value match is processed.
def metadata_key = null
def metadata_key_value_match = null

// Threshold settings for the density map.
double densityThreshold = 1.0
double minimumSampleCount = 1.0
def densityMapMetric = "<density_map_metric>"

// === LIBRARIES ===
import qupath.lib.common.GeneralTools

// === IMAGE AND METADATA ===
if (getProject() == null) {
    throw new IllegalStateException("Open a QuPath project before running this script.")
}

def server = getCurrentServer()
def imageName = GeneralTools.stripExtension(server.getMetadata().getName())
println "Processing: ${imageName}"

def entry = getProjectEntry()
def metadata_key_value = entry.getMetadataValue(metadata_key)
println "${metadata_key}: ${metadata_key_value}"

if (metadata_key_value != metadata_key_value_match) {
    println "Non-matching metadata key value."
    println "Skipped."
    return
}

if (!Double.isFinite(densityThreshold) || !Double.isFinite(minimumSampleCount) ||
        minimumSampleCount < 0) {
    throw new IllegalArgumentException(
            "densityThreshold must be finite and minimumSampleCount must be finite and non-negative."
    )
}
if (densityMapMetric == null || densityMapMetric.trim().isEmpty() ||
        densityMapMetric.startsWith("<")) {
    throw new IllegalArgumentException("Set densityMapMetric to the output annotation class.")
}

// Channel 0 is the density metric; channel 1 is the minimum sample-count filter.
createAnnotationsFromDensityMap(
        imageName,
        [0: densityThreshold, 1: minimumSampleCount],
        densityMapMetric
)

println "Applied density-map thresholds to '${imageName}' with output class '${densityMapMetric}'."
println "Processed: ${imageName}"
