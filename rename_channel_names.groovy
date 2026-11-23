/*
 * Rename image channels.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project with images containing the expected channels.
 *
 * Before running:
 *   - Set the metadata filter and channel names passed to setChannelNames; the number of names must match the channel count.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Updates channel names on matching images.
 */

// === PARAMETERS ===
// Filter by inputs
metadata_key  = null
metadata_key_value_match = null

// Edit channel names directly in SET CHANNEL NAMES.

// === IMAGE INFO ===
// Print name of current image
println "Processing: " + getCurrentServer().getMetadata().getName()

// Below gets the metadata value from the specified metadata key.
entry = getProjectEntry()
metadata_key_value = entry.getMetadataValue(metadata_key)
println metadata_key + ": " + metadata_key_value

// Perform task based on meatadata values for specified meatadata key
if (metadata_key_value == metadata_key_value_match) {
    // === SET CHANNEL NAMES ===
    setChannelNames('<channel_name_1>', '<channel_name_2>', '<channel_name_3>')
} else {
    println "Non-matching metadata key value."
    println "Skipped." 
}

// Completed
println "Processed: " + getCurrentServer().getMetadata().getName()