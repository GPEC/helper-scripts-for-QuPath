/*
 * Apply a fixed threshold to a saved density map named after the current image.
 *
 * Requirements:
 *   - Uses APIs available in QuPath v0.7.0.
 *   - An open project with a saved density map for the current image.
 *
 * Before running:
 *   - Set the metadata filter, thresholdValue, and outputClassName.
 *   - Set densityChannelIndex to select a channel; channel 0 is the target-percentage channel
 *     in maps created by measure_object_area_fraction_density_map.groovy.
 *
 * Run:
 *   Run from QuPath's Script Editor with the target project and image open.
 *
 * Effects:
 *   Creates annotations where the selected density-map channel exceeds thresholdValue.
 *   Existing annotations are not removed; rerunning may create duplicates.
 */

// === PARAMETERS ===
// Set both to null to process all images; otherwise only an exact metadata-value match is processed.
def metadata_key = null
def metadata_key_value_match = null

// Density-map channel and threshold.
int densityChannelIndex = 0
double thresholdValue = 1.0
def outputClassName = "Density threshold"

// === LIBRARIES ===
import qupath.lib.analysis.heatmaps.DensityMaps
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

if (densityChannelIndex < 0) {
    throw new IllegalArgumentException("densityChannelIndex must be zero or greater.")
}
if (!Double.isFinite(thresholdValue)) {
    throw new IllegalArgumentException("thresholdValue must be finite.")
}
if (outputClassName == null || outputClassName.trim().isEmpty()) {
    throw new IllegalArgumentException("outputClassName cannot be empty.")
}

// === LOAD AND APPLY DENSITY MAP ===
def densityMapResources = getProject().getResources(
        DensityMaps.PROJECT_LOCATION,
        DensityMaps.DensityMapBuilder.class,
        "json"
)
if (!densityMapResources.contains(imageName)) {
    throw new IllegalStateException(
            "No saved density map named '${imageName}' was found in the project."
    )
}

def densityMapBuilder = densityMapResources.get(imageName)
if (densityMapBuilder == null) {
    throw new IllegalStateException("The saved density map '${imageName}' could not be loaded.")
}

def densityMapServer = densityMapBuilder.buildServer(getCurrentImageData())
try {
    if (densityChannelIndex >= densityMapServer.nChannels()) {
        throw new IllegalArgumentException(
                "Density channel index ${densityChannelIndex} is outside the available range " +
                "0-${densityMapServer.nChannels() - 1}."
        )
    }

    def channelName = densityMapServer.getChannel(densityChannelIndex).getName()
    println "Applying threshold ${thresholdValue} to channel ${densityChannelIndex}: ${channelName}"

    boolean changesMade = DensityMaps.threshold(
            getCurrentHierarchy(),
            densityMapServer,
            [(densityChannelIndex): thresholdValue],
            outputClassName
    )

    if (changesMade) {
        println "Created threshold annotations with class '${outputClassName}'."
    } else {
        println "No threshold annotations were created."
    }
} finally {
    densityMapServer.close()
}

println "Processed: ${imageName}"
