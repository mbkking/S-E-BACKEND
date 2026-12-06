// DTO de comparaison de versions documentaires M10.
package com.ong.se.document.api.dto;

public record VersionCompareView(VersionView from, VersionView to, boolean fileNameChanged, boolean contentTypeChanged, boolean sizeChanged, boolean hashChanged) {}
