/*
 * Detect nuclei with Cellpose and cytoplasm/cells with InstanSeg, then associate the results.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - Cellpose and InstanSeg extensions, valid model paths, and compatible input channels.
 *
 * Before running:
 *   - Set the metadata filter, annotation class, model paths, device, channels, tile settings, and intermediate-results option.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Creates nuclei, cytoplasm, or combined cell detections and may add intensity measurements; existing detections are cleared between stages.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// relevant annotation classes
def annotationClassName = "<annotation_class_name>"

// Cellpose parameters
// Either specify .useCellposeSAM and/or specify the model name (cyto, nuclei, cyto2, cyto3, ... or a path to your custom model as a string)
// Other models for Cellpose https://cellpose.readthedocs.io/en/latest/models.html
// And for Omnipose: https://omnipose.readthedocs.io/models.html
def pathModel_nuclei = "<model_name>"           // Read above comments
def pixelSizeParameter = <microns_per_pixel>    // Resolution for detection in um
def channelsParameter_nuclei = "<channel_name>" // Select detection channel(s)
def tileSizeParameter = 512                     // If your GPU can take it, make larger tiles to process fewer of them. Useful for Omnipose
def cellprobThresholdParameter = 0.0            // Threshold for the mask detection, defaults to 0.0
def flowThresholdParameter = 0.4                // Threshold for the flows, defaults to 0.4
def diameterParameter = 0.0                     // Median object diameter. Set to 0.0 for the `bact_omni` model or for automatic computation
def cellExpansionParameter_cyto = 0.0           // Approximate cells based upon nucleus expansion
def cellExpansionParameter_nuclei = 0.0         // Approximate cells based upon nucleus expansion
def simplifyParameter = 0                       // Simplification 1.6 by default, set to 0 to get the cellpose masks as precisely as possible

// Instanseg parameters
def modelPathParameter = "C:/Users/sgilbe05/QuPath/v0.7/instanseg/downloaded/fluorescence_nuclei_and_cells-0.1.1"
def deviceParameter = "gpu" // try "mps" on Apple silicon, or "gpu" if you have an Nvidia GPU
def inputChannelsParameter = [
            ColorTransforms.createChannelExtractor("DAPI_AF_R01"),
            ColorTransforms.createChannelExtractor("MHC1-647-CST"),
            ColorTransforms.createChannelExtractor("NaKATPase-647-CST")
            ]
def outputChannelsParameter = 1 // For a 2-channel model with cell outputs, use 0 for nuclei and 1 for full cell, or [0, 1] for both.
def interTilePaddingParameter = 32 // default is 32
def makeMeasurementsParameter = false
def nThreadsParameter = 4 // default is 4
def randomColorsParameter = false
def tileDimsParameter = 2048 // default is 512

// Check intermediate results
def check_intermediate_results = false                    // Stop after cyto and nuclei detection and check their results as seperate detections

// === LIBRARIES ===
import qupath.ext.biop.cellpose.Cellpose2D
import qupath.lib.analysis.features.ObjectMeasurements

// === MAIN ===
// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Below gets the metadata value from the specified metadata key.
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on meatadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {
    // Run detection for the specified annotation class
    def toSelect = getAnnotationObjects().findAll {
        it.getPathClass()?.getName() == annotationClassName
    }
    removeSelectedObjects()
    selectObjects(toSelect)
    def pathObjects = getSelectedObjects()
    if (pathObjects.isEmpty()) {
        throw new Exception("No annotation selected.")
    }
    println "Selected " + toSelect.size() + " annotations of class '" + annotationClassName + "'"
    
    // === BUILD CELLPOSE ===  
    // Cellpose nuclei
    def cellpose_nuclei = Cellpose2D.builder( pathModel_nuclei )
            .pixelSize( pixelSizeParameter )                  // Resolution for detection in um
            .channels( channelsParameter_nuclei )	              // Select detection channel(s)
//            .tempDirectory( new File( '/tmp' ) )              // Temporary directory to export images to. defaults to 'cellpose-temp' inside the QuPath Project
//            .preprocess( ImageOps.Filters.median( 1 ) )       // List of preprocessing ImageOps to run on the images before exporting them
//            .normalizePercentilesGlobal( 0.1, 99.8, 10 )      // Convenience global percentile normalization. arguments are percentileMin, percentileMax, dowsample. If no channel mentioned, arguments are applied for all selected channels. Otherwise, applied only for the selected channel. See https://forum.image.sc/t/cellpose-sam-qupath-extension/112418/27
            .tileSize( tileSizeParameter )                    // If your GPU can take it, make larger tiles to process fewer of them. Useful for Omnipose
//            .cellposeChannels( 1,2 )                          // Overwrites the logic of this plugin with these two values. These will be sent directly to --chan and --chan2
            .cellprobThreshold( cellprobThresholdParameter )  // Threshold for the mask detection, defaults to 0.0
            .flowThreshold( flowThresholdParameter )          // Threshold for the flows, defaults to 0.4
            .diameter( diameterParameter )                    // Median object diameter. Set to 0.0 for the `bact_omni` model or for automatic computation
//            .useOmnipose()                                    // Use omnipose instead
//            .useCellposeSAM()                                 // Use cellposeSAM (i.e. cellpose 4.x.x) env instead of previous versions of cellpose <= v3.x.x
//            .addParameter( "cluster" )                        // Any parameter from cellpose or omnipose not available in the builder.
//            .addParameter( "save_flows" )                     // Any parameter from cellpose or omnipose not available in the builder.
//            .addParameter( "anisotropy", "3" )                // Any parameter from cellpose or omnipose not available in the builder.
            .cellExpansion( cellExpansionParameter_nuclei )   // Approximate cells based upon nucleus expansion
//            .cellConstrainScale( 1.5 )                        // Constrain cell expansion using nucleus size
//            .classify( "My Detections" )                      // PathClass to give newly created objects
//            .measureShape()                                   // Add shape measurements
//            .measureIntensity()                               // Add cell measurements (in all compartments)
//            .createAnnotations()                              // Make annotations instead of detections. This ignores cellExpansion
            .simplify( simplifyParameter )                    // Simplification 1.6 by default, set to 0 to get the cellpose masks as precisely as possible
//            .disableGPU()                                     // Force using CPU.
//            .excludeEdges()                                   // remove cells touching the border => higher priority than constrainToParent()
//            .constrainToParent(false, 15)                     // display all and entirely the cells intersecting the parent annotation, with an optional padding around the parent annotation given in um. Default true and 15um. Ignored if excludeEdges() is called.
            .build()
            
    // === RUN CELLPOSE ===
    // some qp that we need to detect objects
    def imageData  = getCurrentImageData()
    
    cellpose_nuclei.detectObjects(imageData, pathObjects)
    nuclei = getDetectionObjects()
    
    // make sure to clear everything 
    removeDetections()
    
    // === BUILD AND RUN INSTANSEG ===
    qupath.ext.instanseg.core.InstanSeg.builder()
        .modelPath(modelPathParameter)
        .device(deviceParameter)
        .inputChannels(inputChannelsParameter)
        .outputChannels(outputChannelsParameter)
        .interTilePadding(interTilePaddingParameter)
        .makeMeasurements(makeMeasurementsParameter)
        .nThreads(nThreadsParameter)
        .randomColors(randomColorsParameter)
        .tileDims(tileDimsParameter)
        .build()
        .detectObjects()
        
    // save only the cell membrane detections
    cytos = getDetectionObjects()
    
    // make sure to clear everything 
    removeDetections()
    
    // === CHECK INTERMEDIATE RESULTS ===
    // if one wants to check how each step is doing
    if (check_intermediate_results) {
        println "check_separately: true"
        
        // assign classes to distinguish
        nuclei.each{ it.setPathClass(getPathClass("Nucleus"))}
        cytos.each{ it.setPathClass(getPathClass("Cytoplasm"))}
        
        // add objects
        addObjects(cytos) // needed because cellpose detectors remove existing detections
        addObjects(nuclei) // needed because cellpose detectors remove existing detections
        println "Completed cytoplasm then nuclei segmentation. \n Ready for inspection."
        return
    }
    
    // make sure to clear everything 
    removeDetections()
    
    // === COMBINE CYTO WITH NUCLEI ===  
    // Combine cytos and nuclei detections to create cell objects.
    // we check that the nuclei center is inside the cell center and associate them,
    // otherwise we make nuceli annotation both compartments.
    cells = []
    nuclei.each{ nuc ->
        nuc_added_as_cell = false
        cytos.each{ cyto ->
            if ( cyto.getROI().contains( nuc.getROI().getCentroidX() , nuc.getROI().getCentroidY())){
                    cells.add(PathObjects.createCellObject(cyto.getROI(), nuc.getROI(), null, null ));
                    nuc_added_as_cell = true
            }
        }
        if (!nuc_added_as_cell) {
            cells.add(PathObjects.createCellObject(nuc.getROI(), nuc.getROI(), null , null ));
        }
    }
    addObjects(cells)
    insertObjects(cells)
    
    // === MEASUREMENTS ===
    // some qp that we need to measure objects
    def server = getCurrentServer()
    def cal = server.getPixelCalibration()
    def downsample = 1.0
    
    // adapted from : https://forum.image.sc/t/transferring-segmentation-predictions-from-custom-masks-to-qupath/43408/12
    def measurements = ObjectMeasurements.Measurements.values() as List
    def compartments = ObjectMeasurements.Compartments.values() as List // Won't mean much if they aren't cells...
    def shape = ObjectMeasurements.ShapeFeatures.values() as List
//    def cells = getCellObjects()
    for ( cell in cells) {
        ObjectMeasurements.addIntensityMeasurements( server, cell, downsample, measurements, compartments )
        ObjectMeasurements.addCellShapeMeasurements( cell, cal,  shape )
    } 
    fireHierarchyUpdate()
    println "Completed cytoplasm then nuclei segmentation and combined results."
} else {
    println "Non-matching metadata key value."
    println "Skipped." 
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()