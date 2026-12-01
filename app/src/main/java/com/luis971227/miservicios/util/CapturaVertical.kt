package com.luis971227.miservicios.util

import com.journeyapps.barcodescanner.CaptureActivity

/**
 * Actividad de captura del escaner QR en vertical.
 * La CaptureActivity original de la libreria arranca en horizontal;
 * esta subclase se declara en el AndroidManifest con orientacion portrait.
 */
class CapturaVertical : CaptureActivity()
