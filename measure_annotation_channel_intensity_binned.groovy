/*
 * Calculate channel-intensity histograms for annotations and append results to a project CSV.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project with channel metadata, valid pixel range, and calibrated images.
 *
 * Before running:
 *   - Set the metadata filter, annotation class, output CSV name, bin count, intensity limits, and tile size.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Appends histogram rows to a project CSV; header mismatches abort appending and overlapping pixels are counted once per annotation.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// Pixel-intensity measuring parameters
def annotationClassName = "<annotation_class_name>"
def outputFileName = "annotation_channel_intensity_binned.csv"
int numberOfBins = 256
double minimumIntensity = 0.0
double maximumIntensity = 65535.0
int tileSizePixels = 512

// === LIBRARIES ===
import qupath.lib.regions.RegionRequest

// === PARAMETER CHECKS ===
if (numberOfBins <= 0)
    throw new IllegalArgumentException("numberOfBins must be greater than zero.")
if (!(maximumIntensity > minimumIntensity))
    throw new IllegalArgumentException("maximumIntensity must be greater than minimumIntensity.")
if (tileSizePixels <= 0)
    throw new IllegalArgumentException("tileSizePixels must be greater than zero.")

// === IMAGE INFO ===
def imageData = getCurrentImageData()
def server = imageData.getServer()
def imageName = server.getMetadata().getName()
def matchingAnnotations = getAnnotationObjects().findAll {
    it.getPathClass()?.getName() == annotationClassName
}

// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Below gets the metadata value from the specified metadata key.
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on meatadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {
    println "Found ${matchingAnnotations.size()} annotations of class '${annotationClassName}'."
    
    if (matchingAnnotations.isEmpty()) {
        println "No matching annotations; no CSV rows appended."
    } else {
        def metadataChannels = server.getMetadata().getChannels()
        def channelNames = metadataChannels.collect { it.getName() }
        if (channelNames.isEmpty())
            throw new IllegalStateException("Image '${imageName}' has no channel names in its metadata.")
    
        double binWidth = (maximumIntensity - minimumIntensity) / numberOfBins
        long[][] histogramCounts = new long[channelNames.size()][numberOfBins]
        long[] underflowCounts = new long[channelNames.size()]
        long[] overflowCounts = new long[channelNames.size()]
        long[] inRangeCounts = new long[channelNames.size()]
    
        matchingAnnotations.each { annotation ->
            def roi = annotation.getROI()
            if (roi == null)
                return
    
            int xStart = Math.max(0, (int)Math.floor(roi.getBoundsX()))
            int yStart = Math.max(0, (int)Math.floor(roi.getBoundsY()))
            int xEnd = Math.min(server.getWidth(), (int)Math.ceil(roi.getBoundsX() + roi.getBoundsWidth()))
            int yEnd = Math.min(server.getHeight(), (int)Math.ceil(roi.getBoundsY() + roi.getBoundsHeight()))
    
            for (int tileY = yStart; tileY < yEnd; tileY += tileSizePixels) {
                int tileHeight = Math.min(tileSizePixels, yEnd - tileY)
                for (int tileX = xStart; tileX < xEnd; tileX += tileSizePixels) {
                    int tileWidth = Math.min(tileSizePixels, xEnd - tileX)
                    def request = RegionRequest.createInstance(
                            server.getPath(), 1.0, tileX, tileY, tileWidth, tileHeight,
                            roi.getImagePlane())
                    def tile = server.readRegion(request)
                    def raster = tile.getRaster()
    
                    if (raster.getNumBands() < channelNames.size()) {
                        throw new IllegalStateException(
                                "Image '${imageName}' has ${raster.getNumBands()} pixel bands but " +
                                "${channelNames.size()} channel names in its metadata.")
                    }
    
                    for (int localY = 0; localY < raster.getHeight(); localY++) {
                        double imageY = tileY + localY + 0.5
                        for (int localX = 0; localX < raster.getWidth(); localX++) {
                            if (!roi.contains(tileX + localX + 0.5, imageY))
                                continue
    
                            for (int channel = 0; channel < channelNames.size(); channel++) {
                                double intensity = raster.getSampleDouble(localX, localY, channel)
                                if (Double.isNaN(intensity) || Double.isInfinite(intensity))
                                    continue
                                if (intensity < minimumIntensity) {
                                    underflowCounts[channel]++
                                } else if (intensity > maximumIntensity) {
                                    overflowCounts[channel]++
                                } else {
                                    int bin = intensity == maximumIntensity ?
                                            numberOfBins - 1 :
                                            (int)Math.floor((intensity - minimumIntensity) / binWidth)
                                    histogramCounts[channel][bin]++
                                    inRangeCounts[channel]++
                                }
                            }
                        }
                    }
                }
            }
        }
    
        def csvValue = { value ->
            '"' + value.toString().replace('"', '""') + '"'
        }
        def projectDir = getProject().getBaseDirectory()
        def resultsFile = new File(projectDir, outputFileName)
        def header = "Image,Annotation Class,Channel,Bin,Lower Bound,Upper Bound,Pixel Count," +
                "Fraction of In-range Pixels,Underflow Count,Overflow Count"
    
        if (resultsFile.exists()) {
            def existingHeader = resultsFile.withReader("UTF-8") { reader -> reader.readLine() }
            if (existingHeader != header)
                throw new IllegalStateException(
                        "CSV header mismatch in '${resultsFile}'. Existing file was left unchanged.")
        } else {
            resultsFile.withWriter("UTF-8") { writer ->
                writer.writeLine(header)
            }
        }
    
        resultsFile.withWriterAppend("UTF-8") { writer ->
            channelNames.eachWithIndex { channelName, channel ->
                for (int bin = 0; bin < numberOfBins; bin++) {
                    double lowerBound = minimumIntensity + bin * binWidth
                    double upperBound = bin == numberOfBins - 1 ?
                            maximumIntensity :
                            minimumIntensity + (bin + 1) * binWidth
                    double fraction = inRangeCounts[channel] == 0 ?
                            0.0 :
                            histogramCounts[channel][bin] / (double)inRangeCounts[channel]
                    writer.writeLine([
                            csvValue(imageName),
                            csvValue(annotationClassName),
                            csvValue(channelName),
                            bin,
                            lowerBound,
                            upperBound,
                            histogramCounts[channel][bin],
                            fraction,
                            underflowCounts[channel],
                            overflowCounts[channel]
                    ].join(","))
                }
            }
        }
    
        println "Appended ${numberOfBins * channelNames.size()} histogram rows to: ${resultsFile}"
    }
} else {
    println "Non-matching metadata key value."
    println "Skipped." 
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()