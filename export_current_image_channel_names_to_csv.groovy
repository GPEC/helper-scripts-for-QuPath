/*
 * Export channel names for the currently open image to CSV.
 *
 * Requirements:
 *   - An open QuPath project and image.
 *
 * Before running:
 *   - Set the output CSV filename if needed.
 *
 * Run:
 *   Run from QuPath's Script Editor for the project.
 *
 * Effects:
 *   Writes one row per channel to a CSV in the project directory, replacing any existing file with the same name.
 */

def outputFileName = "channel_names.csv"

def server = getCurrentServer()
def imageName = server.getMetadata().getName()
def channelNames = server.getMetadata().getChannels().collect { it.getName() }

if (channelNames.isEmpty())
    throw new IllegalStateException("Image '${imageName}' has no channel names in its metadata.")

def csvEscape = { value ->
    '"' + (value == null ? "" : value.toString()).replace('"', '""') + '"'
}

def outputFile = new File(getProject().getBaseDirectory(), outputFileName)
outputFile.withWriter("UTF-8") { writer ->
    writer.writeLine("Channel")
    channelNames.each { channelName ->
        writer.writeLine(csvEscape(channelName))
    }
}

println "Exported ${channelNames.size()} channel names for '${imageName}' to: ${outputFile.getAbsolutePath()}"