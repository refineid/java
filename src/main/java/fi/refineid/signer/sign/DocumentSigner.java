// Copyright 2026 Petri Koistinen
// SPDX-License-Identifier: Apache-2.0

package fi.refineid.signer.sign;

import java.nio.file.Path;
import java.util.List;

/**
 * One signature at a time, either embedded in a PDF or wrapped in an
 * ASiC-E container.
 */
public interface DocumentSigner {

  /** Signs one PDF into {@code output}, as PAdES. */
  void signPdf(Path document, Path output) throws SigningFailedException;

  /** Signs {@code documents} together into one ASiC-E container at {@code output}. */
  void signContainer(List<Path> documents, Path output) throws SigningFailedException;
}
