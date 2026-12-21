/*
 * Create a QuPath-native density map estimating local object area fraction.
 *
 * Requirements:
 *   - Uses APIs available in QuPath v0.7.0.
 *   - An open project with an image calibrated in microns and object area annotations.
 *
 * Before running:
 *   - Set the metadata filter, annotationClassName, radiusMicrons, and sampleSpacingMicrons.
 *   - Optionally set samplingAreaClassName to restrict sampling to an annotation class, such as a TMA core.
 *   - The saved density map is named after the current image; set overwriteExistingDensityMap to true to replace it.
 *
 * Run:
 *   Run from QuPath's Script Editor with the target image open.
 *
 * Effects:
 *   Adds up to two multipoint annotations to the image and saves a reusable density-map resource in the project.
 *   The named target channel reports target samples as a percent (0-100) of all sampled points; divide by 100 for area fraction.
 *   QuPath also provides a Counts channel for all samples matching the main filter, including target and non-target points.
 *   The generated annotations must remain in the project for the saved map to regenerate.
 *   The saved resource is a map definition, not a precomputed heatmap image; create the map from the
 *   Density maps workflow to view its values.
 */

// === PARAMETERS ===
// Set both to null to process all images; otherwise only an exact metadata-value match is processed.
def metadata_key = null
def metadata_key_value_match = null

// Name of the annotation class to sample within
def annotationClassName = "<object_annotation_class>"

// Density map radius and lattice spacing, in microns.
double radiusMicrons = 50.0
double sampleSpacingMicrons = 5.0

// Display settings for the target-percentage channel and its counts-based opacity.
def colorMapName = "Inferno"
double densityMinDisplay = 0.0
// Set to null to scan the generated map and use its maximum target-percentage value.
// This computes all density-map tiles and can take time on large images.
Double densityMaxDisplay = null
double densityGamma = 1.0
double alphaMinDisplay = 1.0e-6
double alphaMaxDisplay = 7569.0
double alphaGamma = 1.0

// Optional class defining the region where the regular sample grid is placed.
// Set to null to use the full image bounds.
def samplingAreaClassName = null

// Set true only when intentionally replacing an existing project density map of this name.
def overwriteExistingDensityMap = false

// Prevent unexpectedly large point ROIs when this is run on a whole-slide image.
long maxGridPoints = 9999999

// === LIBRARIES ===
import org.locationtech.jts.geom.Coordinate
import org.locationtech.jts.geom.GeometryFactory
import org.locationtech.jts.geom.prep.PreparedGeometryFactory
import org.locationtech.jts.operation.union.UnaryUnionOp
import qupath.lib.analysis.heatmaps.ColorModels
import qupath.lib.analysis.heatmaps.DensityMaps
import qupath.lib.analysis.heatmaps.DensityMaps.DensityMapType
import qupath.lib.color.ColorMaps
import qupath.lib.common.GeneralTools
import qupath.lib.geom.Point2
import qupath.lib.objects.PathObjectFilter
import qupath.lib.objects.PathObjectPredicates
import qupath.lib.objects.PathObjects
import qupath.lib.objects.classes.PathClass
import qupath.lib.regions.ImagePlane
import qupath.lib.roi.ROIs

// === VALIDATION ===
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

def densityMapName = imageName
println "Density map name: ${densityMapName}"

if (annotationClassName == null || annotationClassName.trim().isEmpty() ||
        annotationClassName.startsWith("<")) {
    throw new IllegalArgumentException("Set annotationClassName to the object annotation class.")
}
if (densityMapName == null || densityMapName.trim().isEmpty()) {
    throw new IllegalArgumentException("densityMapName cannot be empty.")
}
if (!Double.isFinite(radiusMicrons) || radiusMicrons <= 0 ||
        !Double.isFinite(sampleSpacingMicrons) || sampleSpacingMicrons <= 0) {
    throw new IllegalArgumentException("radiusMicrons and sampleSpacingMicrons must be positive finite values.")
}
if (colorMapName == null || !ColorMaps.getColorMaps().containsKey(colorMapName) ||
        !Double.isFinite(densityMinDisplay) ||
        (densityMaxDisplay != null &&
                (!Double.isFinite(densityMaxDisplay) || densityMaxDisplay <= densityMinDisplay)) ||
        !Double.isFinite(densityGamma) || densityGamma <= 0 ||
        !Double.isFinite(alphaMinDisplay) || !Double.isFinite(alphaMaxDisplay) ||
        alphaMaxDisplay <= alphaMinDisplay ||
        !Double.isFinite(alphaGamma) || alphaGamma < 0) {
    throw new IllegalArgumentException("Invalid density color-model settings.")
}
if (maxGridPoints <= 0) {
    throw new IllegalArgumentException("maxGridPoints must be positive.")
}

def project = getProject()
def resourceManager = project.getResources(
        DensityMaps.PROJECT_LOCATION,
        DensityMaps.DensityMapBuilder.class,
        "json"
)
if (resourceManager.contains(densityMapName) && !overwriteExistingDensityMap) {
    throw new IllegalStateException(
            "A density map named '${densityMapName}' already exists. Choose another name or set " +
            "overwriteExistingDensityMap = true."
    )
}

def calibration = server.getPixelCalibration()
double pixelWidthMicrons = calibration.getPixelWidthMicrons()
double pixelHeightMicrons = calibration.getPixelHeightMicrons()
if (!Double.isFinite(pixelWidthMicrons) || pixelWidthMicrons <= 0 ||
        !Double.isFinite(pixelHeightMicrons) || pixelHeightMicrons <= 0) {
    throw new IllegalStateException("Valid pixel calibration in microns is required.")
}

// === ANNOTATION GEOMETRY ===
def annotations = getAnnotationObjects()
def targetAnnotations = annotations.findAll {
    it.getPathClass()?.getName() == annotationClassName &&
            it.getROI() != null && it.getROI().isArea()
}
if (targetAnnotations.isEmpty()) {
    throw new IllegalStateException("No area annotations found with class '${annotationClassName}'.")
}

def unionGeometries = { objects, label ->
    def geometries = objects.collect { it.getROI().getGeometry() }.findAll { it != null && !it.isEmpty() }
    if (geometries.isEmpty()) {
        throw new IllegalStateException("No usable area geometry found for ${label}.")
    }
    UnaryUnionOp.union(geometries)
}

def objectGeometry = unionGeometries(targetAnnotations, "class '${annotationClassName}'")
def preparedFactory = new PreparedGeometryFactory()
def preparedObject = preparedFactory.create(objectGeometry)

def samplingAnnotations = []
if (samplingAreaClassName != null) {
    samplingAnnotations = annotations.findAll {
        it.getPathClass()?.getName() == samplingAreaClassName &&
                it.getROI() != null && it.getROI().isArea()
    }
    if (samplingAnnotations.isEmpty()) {
        throw new IllegalStateException("No area annotations found with sampling class '${samplingAreaClassName}'.")
    }
}

def samplingGeometry = samplingAnnotations.isEmpty() ? null :
        unionGeometries(samplingAnnotations, "sampling class '${samplingAreaClassName}'")
def defaultPlane = ImagePlane.getDefaultPlane()
def offPlaneAnnotations = (targetAnnotations + samplingAnnotations).findAll {
    !defaultPlane.equals(it.getROI().getImagePlane())
}
if (!offPlaneAnnotations.isEmpty()) {
    throw new IllegalStateException(
            "This density-map script supports annotations on the default 2D image plane only."
    )
}
def preparedSamplingArea = samplingGeometry == null ? null : preparedFactory.create(samplingGeometry)
def envelope = samplingGeometry == null ? null : samplingGeometry.getEnvelopeInternal()

double minX = samplingGeometry == null ? 0.0 : envelope.getMinX()
double minY = samplingGeometry == null ? 0.0 : envelope.getMinY()
double maxX = samplingGeometry == null ? server.getWidth() : envelope.getMaxX()
double maxY = samplingGeometry == null ? server.getHeight() : envelope.getMaxY()
double spacingPixelsX = sampleSpacingMicrons / pixelWidthMicrons
double spacingPixelsY = sampleSpacingMicrons / pixelHeightMicrons
long countX = (long)Math.ceil((maxX - minX) / spacingPixelsX)
long countY = (long)Math.ceil((maxY - minY) / spacingPixelsY)

if (countX <= 0 || countY <= 0) {
    throw new IllegalStateException("The selected sampling area has no usable extent.")
}
if (countX > maxGridPoints || countY > maxGridPoints ||
        countX > maxGridPoints / countY) {
    throw new IllegalStateException(
            "The sampling grid would exceed maxGridPoints (${countX} x ${countY} candidate points). " +
            "Restrict the sampling area, increase sampleSpacingMicrons, or raise maxGridPoints deliberately."
    )
}

// === CREATE A REGULAR POINT SAMPLE ===
def geometryFactory = new GeometryFactory()
def nonObjectSamplePoints = new ArrayList<Point2>()
def objectSamplePoints = new ArrayList<Point2>()

for (long row = 0; row < countY; row++) {
    double y = minY + (row + 0.5) * spacingPixelsY
    for (long column = 0; column < countX; column++) {
        double x = minX + (column + 0.5) * spacingPixelsX
        def pointGeometry = geometryFactory.createPoint(new Coordinate(x, y))

        if (preparedSamplingArea != null && !preparedSamplingArea.covers(pointGeometry))
            continue

        def point = new Point2(x, y)
        if (preparedObject.covers(pointGeometry))
            objectSamplePoints.add(point)
        else
            nonObjectSamplePoints.add(point)
    }
}

long totalSamplePoints = nonObjectSamplePoints.size() + objectSamplePoints.size()
if (totalSamplePoints == 0) {
    throw new IllegalStateException("No sample points fell inside the selected sampling area.")
}

def imagePlane = ImagePlane.getDefaultPlane()
def sampleClassPrefix = "Area fraction ${densityMapName}"
def nonObjectSamplesClassName = "${annotationClassName} negative area"
def objectSamplesClassName = "${annotationClassName} positive area"
def markerPrefix = "${densityMapName} point sample: "

def generatedAnnotations = []
if (!nonObjectSamplePoints.isEmpty()) {
    def nonObjectSamples = PathObjects.createAnnotationObject(
            ROIs.createPointsROI(nonObjectSamplePoints, imagePlane),
            PathClass.fromString(nonObjectSamplesClassName)
    )
    nonObjectSamples.setName(markerPrefix + "other")
    generatedAnnotations.add(nonObjectSamples)
}
if (!objectSamplePoints.isEmpty()) {
    def objectSamples = PathObjects.createAnnotationObject(
            ROIs.createPointsROI(objectSamplePoints, imagePlane),
            PathClass.fromString(objectSamplesClassName)
    )
    objectSamples.setName(markerPrefix + "object")
    generatedAnnotations.add(objectSamples)
}

// Replace only annotations previously generated by this script for this map name.
def previousGeneratedAnnotations = annotations.findAll {
    it.getName() == markerPrefix + "other" || it.getName() == markerPrefix + "object"
}
if (!previousGeneratedAnnotations.isEmpty()) {
    removeObjects(previousGeneratedAnnotations, true)
}
addObjects(generatedAnnotations)

// === SAVE THE NATIVE DENSITY MAP RESOURCE ===
def mainObjectFilter = PathObjectPredicates.filter(PathObjectFilter.ANNOTATIONS)
        .and(PathObjectPredicates.filter(PathObjectFilter.ROI_POINT))
        .and(PathObjectPredicates.exactClassification(
                PathClass.fromString(nonObjectSamplesClassName),
                PathClass.fromString(objectSamplesClassName)
        ))
def objectObjectFilter = PathObjectPredicates.filter(PathObjectFilter.ANNOTATIONS)
        .and(PathObjectPredicates.filter(PathObjectFilter.ROI_POINT))
        .and(PathObjectPredicates.exactClassification(PathClass.fromString(objectSamplesClassName)))

def densityMapBuilder = DensityMaps.builder(mainObjectFilter)
        .type(DensityMapType.PERCENT)
        .radius(radiusMicrons)
        .addDensities(annotationClassName + " area fraction (%)", objectObjectFilter)

double resolvedDensityMaxDisplay
if (densityMaxDisplay == null) {
    def densityServer = densityMapBuilder.buildServer(getCurrentImageData())
    double maximumDensity = Double.NEGATIVE_INFINITY
    try {
        def tileRequests = densityServer.getTileRequestManager().getTileRequestsForLevel(0)
        if (tileRequests.isEmpty()) {
            throw new IllegalStateException("The generated density map contains no tiles.")
        }
        tileRequests.each { tileRequest ->
            def tile = densityServer.readRegion(tileRequest.getRegionRequest())
            if (tile == null) {
                throw new IllegalStateException(
                        "Could not read a density-map tile while calculating its maximum display value."
                )
            }
            def raster = tile.getRaster()
            if (raster.getNumBands() < 1) {
                throw new IllegalStateException("The generated density map has no target-density channel.")
            }
            for (int y = 0; y < raster.getHeight(); y++) {
                for (int x = 0; x < raster.getWidth(); x++) {
                    double value = raster.getSampleDouble(x, y, 0)
                    if (Double.isFinite(value))
                        maximumDensity = Math.max(maximumDensity, value)
                }
            }
        }
    } finally {
        densityServer.close()
    }

    if (!Double.isFinite(maximumDensity)) {
        throw new IllegalStateException(
                "The target-density channel contains no finite values; cannot determine densityMaxDisplay."
        )
    }
    if (maximumDensity <= densityMinDisplay) {
        throw new IllegalStateException(
                "The maximum target density (${maximumDensity}) must exceed densityMinDisplay " +
                "(${densityMinDisplay}); set densityMaxDisplay manually or check the sample annotations."
        )
    }
    resolvedDensityMaxDisplay = maximumDensity
    println "Automatically determined densityMaxDisplay: ${resolvedDensityMaxDisplay}"
} else {
    resolvedDensityMaxDisplay = densityMaxDisplay
}

def colorModelBuilder = ColorModels.createColorModelBuilder(
        ColorModels.createBand(
                colorMapName,
                0,
                densityMinDisplay,
                resolvedDensityMaxDisplay,
                densityGamma
        ),
        ColorModels.createBand(
                null,
                1,
                alphaMinDisplay,
                alphaMaxDisplay,
                alphaGamma
        )
)

def densityMap = DensityMaps.builder(densityMapBuilder)
        .colorModel(colorModelBuilder)

resourceManager.put(densityMapName, densityMap)

println "Saved native QuPath density map: ${densityMapName}"
println "Target annotation class: ${annotationClassName}"
println "Radius: ${radiusMicrons} microns"
println "Sample grid spacing: ${sampleSpacingMicrons} microns"
println "Color map: ${colorMapName}, target range: ${densityMinDisplay}-${resolvedDensityMaxDisplay}%"
println "Counts-based opacity range: ${alphaMinDisplay}-${alphaMaxDisplay}"
println "Sample points: ${totalSamplePoints}"
println "Points within object annotations: ${objectSamplePoints.size()}"
println "Use the '${annotationClassName} area fraction (%)' channel for the target fraction; the Counts channel includes both sample classes."
println "Generated point annotations are retained in the hierarchy and must remain for the saved map to regenerate."
println "Processed: ${imageName}"
