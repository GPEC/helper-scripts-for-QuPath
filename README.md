# QuPath Groovy Scripts

Helper scripts for running common tasks in the QuPath Script Editor. Some scripts process multiple images in an open QuPath project, while others operate on the currently open image.

Most scripts include requirements, parameters, usage instructions, and expected effects in comments near the top of the file. The scripts were generally tested with QuPath v0.7.0.

## General usage

1. Open the relevant QuPath project and image.
2. Open the `.groovy` file in **Automate → Script Editor**.
3. Review and update placeholders such as `<annotation_class_name>`, `<channel_name>`, model paths, or output directories.
4. Review any metadata or annotation filters.
5. Run the script.
6. Save the project when processing data that should be preserved.

Many project-level scripts use a metadata filter:

```groovy
def metadata_key = "<metadata_key>"
def metadata_key_value_match = "<expected_value>"
```

Set these only to values corresponding to images that should be processed. Review the script carefully before running it across a project.

> [!WARNING]
> Some scripts permanently delete annotations or detections. Back up the project or export objects before running destructive scripts.

## Classification

| Script | Description |
|---|---|
| [apply_object_classifier.groovy](apply_object_classifier.groovy) | Applies a named object classifier to matching project images. |
| [apply_pixel_classifier.groovy](apply_pixel_classifier.groovy) | Applies a pixel classifier within matching annotations. |
| [apply_density_map_threshold.groovy](apply_density_map_threshold.groovy) | Creates annotations from a saved density map named after the current image using density and minimum-count thresholds. |
| [tissue_compartment_segmentation.groovy](tissue_compartment_segmentation.groovy) | Applies a classifier beneath tissue annotations to create compartment annotations. |
| [verify_object_classifier.groovy](verify_object_classifier.groovy) | Compares object-level classification results on detections to human-annotated ground truth annotations. |
| [verify_pixel_classifier.groovy](verify_pixel_classifier.groovy) | Compares pixel-level classification results on detections to human-annotated ground truth annotations. |
| [optimal_single_measurement_classifier.groovy](optimal_single_measurement_classifier.groovy) | Finds an optimal threshold for one detection measurement using ground-truth classes. |

## Tissue detection and areas

| Script | Description |
|---|---|
| [tissue_detection.groovy](tissue_detection.groovy) | Performs tissue detection for selected or matching annotations. |
| [tissue_detection_individual_classifiers.groovy](tissue_detection_individual_classifiers.groovy) | Runs individual tissue classifiers on project images. |
| [tissue_area_from_tissue_detection_and_manual_refinement.groovy](tissue_area_from_tissue_detection_and_manual_refinement.groovy) | Combines tissue detections with manual exclusions and inclusions to create a refined tissue area. |
| [intersect_of_tissue_area_and_sample_area.groovy](intersect_of_tissue_area_and_sample_area.groovy) | Calculates the intersection between tissue and sample-area annotations. |
| [sample_area_overlapping_tissue_area.groovy](sample_area_overlapping_tissue_area.groovy) | Finds or creates sample areas that overlap tissue-area annotations. |

## Cell and object segmentation

These scripts require the relevant QuPath extension and a compatible model.

| Script | Description |
|---|---|
| [cell_segmentation_cellpose.groovy](cell_segmentation_cellpose.groovy) | Runs Cellpose detection within annotations. |
| [cell_segmentation_cellpose_cyto_then_nuclei.groovy](cell_segmentation_cellpose_cyto_then_nuclei.groovy) | Runs cytoplasm segmentation with Cellpose, followed by nuclei segmentation. |
| [cell_segmentation_cellpose_nuclei_and_instanseg_cytoplasm.groovy](cell_segmentation_cellpose_nuclei_and_instanseg_cytoplasm.groovy) | Runs Cellpose nuclei segmentation and InstanSeg cytoplasm segmentation. |
| [cell_segmentation_instanseg.groovy](cell_segmentation_instanseg.groovy) | Runs InstanSeg within matching annotations. |
| [cell_segmentation_stardist.groovy](cell_segmentation_stardist.groovy) | Runs StarDist nuclei detection and optionally adds shape and intensity measurements. |
| [convert_detections_to_annotations.groovy](convert_detections_to_annotations.groovy) | Converts detections into annotations and optionally removes the detections. |

## Object editing

| Script | Description |
|---|---|
| [delete_all_objects.groovy](delete_all_objects.groovy) | Deletes all objects from matching images. |
| [delete_all_detections.groovy](delete_all_detections.groovy) | Deletes all detections from matching images. |
| [delete_detections_from_selected_annotation.groovy](delete_detections_from_selected_annotation.groovy) | Deletes direct child detections beneath the selected annotation. |
| [delete_specific_annotations.groovy](delete_specific_annotations.groovy) | Deletes annotations belonging to a configured class. |
| [delete_annotations_until_equal_to_number_of_other_annotation_class.groovy](delete_annotations_until_equal_to_number_of_other_annotation_class.groovy) | Deletes or reclassifies excess annotations so a target class matches a reference class count. |
| [lock_annotations.groovy](lock_annotations.groovy) | Locks matching annotations. |
| [rename_annotation_class.groovy](rename_annotation_class.groovy) | Renames an annotation class. |
| [convert_annotation_current_class_name_to_new_class_name.groovy](convert_annotation_current_class_name_to_new_class_name.groovy) | Reclassifies annotations from one class name to another. |

## Measurements

| Script | Description |
|---|---|
| [measure_annotation_intensity_features.groovy](measure_annotation_intensity_features.groovy) | Measures intensity features for selected annotations. |
| [measure_detection_intensity_features.groovy](measure_detection_intensity_features.groovy) | Measures intensity features for detections. |
| [measure_annotation_channel_intensity_binned.groovy](measure_annotation_channel_intensity_binned.groovy) | Measures binned channel intensity values for annotations. |
| [measure_object_area_fraction_density_map.groovy](measure_object_area_fraction_density_map.groovy) | Creates and saves a native density-map definition estimating local area fraction from area annotations using a regular point-sampling grid. |

The area-fraction density map is an approximation controlled by its sample-grid spacing. It adds up to two multipoint annotations to the image; retain them and save the project so the saved density-map definition can be regenerated. Its name is taken from the current image name without the file extension. Set `metadata_key` and `metadata_key_value_match` to skip images that do not match the selected metadata. Set `densityMaxDisplay` to `null` to scan the generated map and use its maximum target-percentage value (this computes all map tiles). The saved definition is not a precomputed heatmap image: use QuPath's **Density maps** workflow to create and view the map. In a `PERCENT` map, use the named target-percentage channel for area fraction; QuPath also includes a `Counts` channel that counts both target and non-target sample points in the local radius.

## Import and export

| Script | Description |
|---|---|
| [import_annotations_from_geojson.groovy](import_annotations_from_geojson.groovy) | Imports annotations from GeoJSON. |
| [export_annotations_as_geoJSON.groovy](export_annotations_as_geoJSON.groovy) | Exports annotations as GeoJSON. |
| [export_detections_as_geoJSON.groovy](export_detections_as_geoJSON.groovy) | Exports detections as GeoJSON. |
| [export_annotations_and_detections_as_geoJSON.groovy](export_annotations_and_detections_as_geoJSON.groovy) | Exports annotations and detections as GeoJSON. |
| [export_detections_as_points_with_specific_annotation_class_as_geoJSON.groovy](export_detections_as_points_with_specific_annotation_class_as_geoJSON.groovy) | Exports detection centroids associated with a specific annotation class as point GeoJSON. |
| [export_annotations_as_labeled_image.groovy](export_annotations_as_labeled_image.groovy) | Exports annotations to a labeled image. |
| [export_detections_as_labeled_image.groovy](export_detections_as_labeled_image.groovy) | Exports detections to a labeled image. |
| [export_specific_detections_as_labeled_image.groovy](export_specific_detections_as_labeled_image.groovy) | Exports selected detections or a specific detection class to a labeled image. |
| [apply_TMA_dearray.groovy](apply_TMA_dearray.groovy) | Exports square OME-TIFF pyramid patches for TMA cores. |

## Project and metadata utilities

| Script | Description |
|---|---|
| [duplicate_image.groovy](duplicate_image.groovy) | Creates duplicate project entries and optionally adds suffixes to their names. |
| [export_current_image_channel_names_to_csv.groovy](export_current_image_channel_names_to_csv.groovy) | Exports channel names for the currently open image to CSV. |
| [rename_channel_names.groovy](rename_channel_names.groovy) | Renames channels in matching images. |
| [rename_metadata_key.groovy](rename_metadata_key.groovy) | Renames a metadata key while preserving its value. |