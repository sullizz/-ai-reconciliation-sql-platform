import type { FormInstance } from 'antd';

export const DESCRIPTION_REQUIRED_ERROR = '请填写业务场景描述';

export const mergeConfigFormValues = (
  allValues: Record<string, any>,
  validatedValues?: Record<string, any>
): Record<string, any> => ({
  ...allValues,
  ...(validatedValues || {}),
});

export const resolveConfigFormValues = (
  form: Pick<FormInstance, 'getFieldsValue'>,
  validatedValues?: Record<string, any>
): Record<string, any> => {
  const mergedValues = mergeConfigFormValues(form.getFieldsValue(true), validatedValues);
  const normalizedDescription =
    typeof mergedValues.description === 'string' ? mergedValues.description.trim() : '';

  if (!normalizedDescription) {
    throw new Error(DESCRIPTION_REQUIRED_ERROR);
  }

  return {
    ...mergedValues,
    description: normalizedDescription,
  };
};
