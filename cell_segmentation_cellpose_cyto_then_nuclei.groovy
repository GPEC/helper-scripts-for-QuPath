/*
 * Run separate cytoplasm and nuclei Cellpose models, then combine nuclei contained by cells.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - The Cellpose QuPath extension and compatible cytoplasm and nuclei models.
 *
 * Before running:
 *   - Set the metadata filter, parent annotation, models, channels, pixel size, thresholds, expansions, and optional intermediate-results mode.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Replaces existing detections with combined cell detections; detections are cleared between stages. Intermediate mode can stop for inspection.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// relevant annotation classes
def annotationClassName = "<annotation_class_name>"

// Cellpose inputs
// Either specify .useCellposeSAM and/or specify the model name (cyto, nuclei, cyto2, cyto3, ... or a path to your custom model as a string)
// Other models for Cellpose https://cellpose.readthedocs.io/en/latest/models.html
// And for Omnipose: https://omnipose.readthedocs.io/models.html
def pathModel_cyto = "<model_name>"             // Read above comments
def pathModel_nuclei = "<model_name>"           // Read above comments
def pixelSizeParameter = <microns_per_pixel>    // Resolution for detection in um
// def channelsParameter_cyto = ("<channel_name1>", "<channel_name2>")   // Select detection channel(s). Must be entered directly in cyto Cellpose2D builder as this is not accepted.
def channelsParameter_nuclei = "<channel_name3>"// Select detection channel(s)
def tileSizeParameter = 512                     // If your GPU can take it, make larger tiles to process fewer of them. Useful for Omnipose
def cellprobThresholdParameter = 0.0            // Threshold for the mask detection, defaults to 0.0
def flowThresholdParameter = 0.4                // Threshold for the flows, defaults to 0.4
def diameterParameter = 0.0                     // Median object diameter. Set to 0.0 for the `bact_omni` model or for automatic computation
def cellExpansionParameter_cyto = 0.0           // Approximate cells based upon nucleus expansion
def cellExpansionParameter_nuclei = 0.0         // Approximate cells based upon nucleus expansion
def simplifyParameter = 0                       // Simplification 1.6 by default, set to 0 to get the cellpose masks as precisely as possible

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
    // Cellpose Cyto
    def cellpose_cyto = Cellpose2D.builder( pathModel_cyto )
            .pixelSize( pixelSizeParameter )                  // Resolution for detection in um
            .channels( "<channel_name1>", "<channel_name2>" )   // Select detection channel(s)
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
            .cellExpansion( cellExpansionParameter_cyto )          // Approximate cells based upon nucleus expansion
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
    
    // make sure to clear everything 
    removeDetections()
    
    // === RUN CELLPOSE ===
    // some qp that we need to detect objects
    def imageData  = getCurrentImageData()
    //
    cellpose_cyto.detectObjects(imageData, pathObjects)
    cytos = getDetectionObjects()
    cellpose_nuclei.detectObjects(imageData, pathObjects)
    nuclei = getDetectionObjects()
    
    // === CHECK INTERMEDIATE RESULTS ===
    // if one wants to check how each step is doing
    if (check_intermediate_results) {
        println "check_separately: true"
        cytos.each{ it.setPathClass(getPathClass("Cytoplasm"))}
        nuclei.each{ it.setPathClass(getPathClass("Nucleus"))}
        addObjects(cytos) // needed because cellpose detectors remove existing detections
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