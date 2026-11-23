/*
 * Run Cellpose detection within matching annotations.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - The Cellpose QuPath extension, a compatible model and environment, and sufficient GPU or CPU resources.
 *
 * Before running:
 *   - Set the metadata filter, annotation class, model, pixel size, channel, tile size, thresholds, diameter, expansion, and optional SAM/Omnipose settings.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Deletes existing detections before creating new Cellpose detections in matching annotations.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = 'sample_area_segmentation_model'
metadata_key_value_match = 'true'

// relevant annotation classes
def annotationClassName = "intersection"

// Cellpose inputs
// Specify the model name (cyto3, etc. ... or a path to your custom model as a string)
// Other models for Cellpose https://cellpose.readthedocs.io/en/latest/models.html
// And for Omnipose: https://omnipose.readthedocs.io/models.html
// If using >4.0.0 cellpose model, e.g. cpsam, uncomment .useCellposeSAM in Cellpose2D builder
// If using Omnipose model, e.g. cyto2_omni, uncomment .useOmniposeSAM in Cellpose2D builder
def pathModel = '<model_name>'                 // Read above comments
def pixelSizeParameter = <microns_per_pixel>    // Resolution for detection in um
def channelsParameter = "<channel_name>"          // Select detection channel(s). First channel = 0. If two input channels: under Cellpose2D builder 1) specify .channels, and 2) uncomment .cellposeChannels
def tileSizeParameter = 512             // If your GPU can take it, make larger tiles to process fewer of them. Useful for Omnipose
def cellprobThresholdParameter = 0.0    // Threshold for the mask detection, defaults to 0.0
def flowThresholdParameter = 0.4        // Threshold for the flows, defaults to 0.4
def diameterParameter = 0.0             // Median object diameter. Set to 0.0 for the `bact_omni` model or for automatic computation
def cellExpansionParameter = 0          // Approximate cells based upon nucleus expansion
def simplifyParameter = 0               // Simplification 1.6 by default, set to 0 to get the cellpose masks as precisely as possible

// === LIBRARIES ===
import qupath.ext.biop.cellpose.Cellpose2D

// === IMAGE INFO ===
// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Below gets the metadata value from the specified metadata key.
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on meatadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {
    // Get matching annotations
    def toSelect = getAnnotationObjects().findAll {
        it.getPathClass()?.getName() == annotationClassName
    }
    removeSelectedObjects()
    selectObjects(toSelect)
    println "Selected " + toSelect.size() + " annotations of class '" + annotationClassName + "'"
    
    // === BUILD CELLPOSE ===
    def cellpose = Cellpose2D.builder( pathModel )
            .pixelSize( pixelSizeParameter )                  // Resolution for detection in um
            .channels( channelsParameter )	              // Select detection channel(s)
//            .tempDirectory( new File( '/tmp' ) )              // Temporary directory to export images to. defaults to 'cellpose-temp' inside the QuPath Project
//            .preprocess( ImageOps.Filters.median( 1 ) )       // List of preprocessing ImageOps to run on the images before exporting them
//            .normalizePercentilesGlobal( 0.1, 99.8, 10 )      // Convenience global percentile normalization. arguments are percentileMin, percentileMax, dowsample. If no channel mentioned, arguments are applied for all selected channels. Otherwise, applied only for the selected channel. See https://forum.image.sc/t/cellpose-sam-qupath-extension/112418/27
            .tileSize( tileSizeParameter )                    // If your GPU can take it, make larger tiles to process fewer of them. Useful for Omnipose
//            .cellposeChannels( 0,1 )                          // Overwrites the logic of this plugin with these two values. These will be sent directly to --chan and --chan2
            .cellprobThreshold( cellprobThresholdParameter )  // Threshold for the mask detection, defaults to 0.0
            .flowThreshold( flowThresholdParameter )          // Threshold for the flows, defaults to 0.4
            .diameter( diameterParameter )                    // Median object diameter. Set to 0.0 for the `bact_omni` model or for automatic computation
//            .useOmnipose()                                    // Use omnipose instead
            .useCellposeSAM()                                 // Use cellposeSAM (i.e. cellpose 4.x.x) env instead of previous versions of cellpose <= v3.x.x
//            .addParameter( "cluster" )                        // Any parameter from cellpose or omnipose not available in the builder.
//            .addParameter( "save_flows" )                     // Any parameter from cellpose or omnipose not available in the builder.
//            .addParameter( "anisotropy", "3" )                // Any parameter from cellpose or omnipose not available in the builder.
            .cellExpansion( cellExpansionParameter )          // Approximate cells based upon nucleus expansion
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
    def imageData = getCurrentImageData()
    cellpose.detectObjects( imageData, toSelect )
    
    //deselect all annotations
    getCurrentHierarchy().getSelectionModel().clearSelection()
} else {
    println "Non-matching metadata key value."
    println "Skipped." 
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()