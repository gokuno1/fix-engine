/**
 * FIX message validation utilities.
 * 
 * <p>This package provides validation functionality for FIX messages:</p>
 * 
 * <ul>
 *   <li>{@code MessageValidator} - Validates complete FIX messages</li>
 *   <li>{@code FieldValidator} - Validates individual field values</li>
 *   <li>{@code ValidationException} - Exception for validation errors</li>
 * </ul>
 * 
 * <h2>Validation Types</h2>
 * <ul>
 *   <li><b>Structural Validation</b> - Checksum, body length, required fields</li>
 *   <li><b>Type Validation</b> - Field data types (int, double, date, etc.)</li>
 *   <li><b>Value Validation</b> - Enum values (Side, OrdType, etc.)</li>
 *   <li><b>Business Validation</b> - Message-specific required fields</li>
 * </ul>
 * 
 * <h2>Usage Example</h2>
 * <pre>{@code
 * MessageValidator validator = new MessageValidator();
 * 
 * try {
 *     validator.validate(message);
 * } catch (ValidationException e) {
 *     System.err.println("Validation failed: " + e.getMessage());
 * }
 * }</pre>
 * 
 * @since 1.0.0
 */
package com.fixprotocol.validation;
