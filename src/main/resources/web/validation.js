export function validatePasswordChange(currentPassword, newPassword, confirmPassword) {
  if (!currentPassword) return "Enter your current password.";
  if (newPassword.length < 8 || newPassword.length > 128) {
    return "The new password must contain 8–128 characters.";
  }
  if (newPassword !== confirmPassword) return "The new passwords do not match.";
  return "";
}

export function validateEmployeeInput(employee) {
  if (!employee.username?.trim()) return "A username is required.";
  if (!employee.fullName?.trim()) return "A full name is required.";
  if (!employee.department?.trim()) return "A department is required.";
  if (!employee.jobTitle?.trim()) return "A job title is required.";
  return "";
}
