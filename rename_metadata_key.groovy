/*
 * Rename or remove a project metadata key across project entries.
 *
 * Requirements:
 *   - Tested with QuPath v0.7.0.
 *   - An open project.
 *
 * Before running:
 *   - Set oldKey, newKey, and removeKey; verify the destination key before renaming.
 *
 * Run:
 *   Run from QuPath's Script Editor.
 *
 * Effects:
 *   Updates or removes metadata in project entries; existing values under the new key may be overwritten.
 */
 
// === PARAMETERS ===
String oldKey = "sample_area_segmentation_model"
removeKey = false
String newKey = "sample_area_manual_centers"

// === MAIN ===
if (removeKey) {
    for (var entry in getProject().getImageList()) {
        if (entry.metadata.containsKey(oldKey)) {
            var value = entry.metadata[oldKey]
            entry.metadata.remove(oldKey)
        }
    }
} else {
    for (var entry in getProject().getImageList()) {
        if (entry.metadata.containsKey(oldKey)) {
            var value = entry.metadata[oldKey]
            entry.metadata[newKey] = value
            entry.metadata.remove(oldKey)
        }
    }
}

// Completed
if (removeKey) {
    println "Removed metadata key '" + oldKey + "'"
} else {
    println "Renamed metadata key '" + oldKey + "' to '" + newKey + "'"
}