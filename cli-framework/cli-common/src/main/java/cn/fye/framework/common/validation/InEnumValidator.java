package cn.fye.framework.common.validation;

import cn.fye.framework.common.core.ArrayValuable;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class InEnumValidator implements ConstraintValidator<InEnum, Object> {

	private Set<Object> values;

	private String valuesStr;

	@Override
	public void initialize(InEnum annotation) {
		// 获取枚举类的所有实例
		ArrayValuable<?>[] enumConstants = annotation.value().getEnumConstants();
		if (enumConstants == null || enumConstants.length == 0) {
			this.values = Collections.emptySet();
			this.valuesStr = "[]";
		}
		else {
			// 取第一个实例的 array() 即可得到所有合法值
			Object[] array = enumConstants[0].array();
			this.values = new HashSet<>(Arrays.asList(array));
			this.valuesStr = Arrays.toString(array);
		}
	}

	@Override
	public boolean isValid(Object value, ConstraintValidatorContext context) {
		// 1. 空值校验逻辑
		if (value == null) {
			return true;
		}

		// 2. 匹配校验
		if (values.contains(value)) {
			return true;
		}

		// 3. 校验失败，动态处理提示信息
		context.disableDefaultConstraintViolation();
		// 使用预处理好的字符串，避免每次 isValid 都执行 toString()
		String template = context.getDefaultConstraintMessageTemplate()
				.replace("{value}", valuesStr);

		context.buildConstraintViolationWithTemplate(template)
				.addConstraintViolation();
		return false;
	}
}

