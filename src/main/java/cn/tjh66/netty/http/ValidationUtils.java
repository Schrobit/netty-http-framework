package cn.tjh66.netty.http;

import java.util.*;
import java.util.regex.Pattern;
import java.util.function.Predicate;

/**
 * 验证工具类
 * 提供常用的参数验证方法
 * 
 * @author Schrobit
 * @email admin@tjh66.cn
 */
public class ValidationUtils {
    
    // 常用正则表达式
    private static final Pattern EMAIL_PATTERN = Pattern.compile(
        "^[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}$");
    
    private static final Pattern PHONE_PATTERN = Pattern.compile(
        "^1[3-9]\\d{9}$");
    
    private static final Pattern ID_CARD_PATTERN = Pattern.compile(
        "^[1-9]\\d{5}(18|19|20)\\d{2}((0[1-9])|(1[0-2]))(([0-2][1-9])|10|20|30|31)\\d{3}[0-9Xx]$");
    
    private static final Pattern URL_PATTERN = Pattern.compile(
        "^(https?|ftp)://[^\\s/$.?#].[^\\s]*$");
    
    /**
     * 验证结果类
     */
    public static class ValidationResult {
        private final boolean valid;
        private final List<String> errors;
        
        public ValidationResult(boolean valid, List<String> errors) {
            this.valid = valid;
            this.errors = errors != null ? errors : new ArrayList<>();
        }
        
        public boolean isValid() {
            return valid;
        }
        
        public List<String> getErrors() {
            return Collections.unmodifiableList(errors);
        }
        
        public String getFirstError() {
            return errors.isEmpty() ? null : errors.get(0);
        }
        
        public String getAllErrors() {
            return String.join("; ", errors);
        }
    }
    
    /**
     * 验证器构建器
     */
    public static class Validator {
        private final List<String> errors = new ArrayList<>();
        
        /**
         * 验证字符串不为空
         */
        public Validator notEmpty(String value, String fieldName) {
            if (value == null || value.trim().isEmpty()) {
                errors.add(fieldName + " cannot be empty");
            }
            return this;
        }
        
        /**
         * 验证字符串不为null
         */
        public Validator notNull(Object value, String fieldName) {
            if (value == null) {
                errors.add(fieldName + " cannot be null");
            }
            return this;
        }
        
        /**
         * 验证字符串长度
         */
        public Validator length(String value, int min, int max, String fieldName) {
            if (value != null) {
                int length = value.length();
                if (length < min || length > max) {
                    errors.add(fieldName + " length must be between " + min + " and " + max);
                }
            }
            return this;
        }
        
        /**
         * 验证最小长度
         */
        public Validator minLength(String value, int min, String fieldName) {
            if (value != null && value.length() < min) {
                errors.add(fieldName + " must be at least " + min + " characters long");
            }
            return this;
        }
        
        /**
         * 验证最大长度
         */
        public Validator maxLength(String value, int max, String fieldName) {
            if (value != null && value.length() > max) {
                errors.add(fieldName + " must be at most " + max + " characters long");
            }
            return this;
        }
        
        /**
         * 验证数字范围
         */
        public Validator range(Number value, Number min, Number max, String fieldName) {
            if (value != null) {
                double val = value.doubleValue();
                double minVal = min.doubleValue();
                double maxVal = max.doubleValue();
                if (val < minVal || val > maxVal) {
                    errors.add(fieldName + " must be between " + min + " and " + max);
                }
            }
            return this;
        }
        
        /**
         * 验证最小值
         */
        public Validator min(Number value, Number min, String fieldName) {
            if (value != null && value.doubleValue() < min.doubleValue()) {
                errors.add(fieldName + " must be at least " + min);
            }
            return this;
        }
        
        /**
         * 验证最大值
         */
        public Validator max(Number value, Number max, String fieldName) {
            if (value != null && value.doubleValue() > max.doubleValue()) {
                errors.add(fieldName + " must be at most " + max);
            }
            return this;
        }
        
        /**
         * 验证邮箱格式
         */
        public Validator email(String value, String fieldName) {
            if (value != null && !EMAIL_PATTERN.matcher(value).matches()) {
                errors.add(fieldName + " must be a valid email address");
            }
            return this;
        }
        
        /**
         * 验证手机号格式
         */
        public Validator phone(String value, String fieldName) {
            if (value != null && !PHONE_PATTERN.matcher(value).matches()) {
                errors.add(fieldName + " must be a valid phone number");
            }
            return this;
        }
        
        /**
         * 验证身份证号格式
         */
        public Validator idCard(String value, String fieldName) {
            if (value != null && !ID_CARD_PATTERN.matcher(value).matches()) {
                errors.add(fieldName + " must be a valid ID card number");
            }
            return this;
        }
        
        /**
         * 验证URL格式
         */
        public Validator url(String value, String fieldName) {
            if (value != null && !URL_PATTERN.matcher(value).matches()) {
                errors.add(fieldName + " must be a valid URL");
            }
            return this;
        }
        
        /**
         * 验证正则表达式
         */
        public Validator pattern(String value, Pattern pattern, String fieldName, String message) {
            if (value != null && !pattern.matcher(value).matches()) {
                errors.add(message != null ? message : fieldName + " format is invalid");
            }
            return this;
        }
        
        /**
         * 验证正则表达式
         */
        public Validator pattern(String value, String regex, String fieldName, String message) {
            return pattern(value, Pattern.compile(regex), fieldName, message);
        }
        
        /**
         * 验证值在指定集合中
         */
        public Validator in(Object value, Collection<?> collection, String fieldName) {
            if (value != null && !collection.contains(value)) {
                errors.add(fieldName + " must be one of: " + collection);
            }
            return this;
        }
        
        /**
         * 验证值不在指定集合中
         */
        public Validator notIn(Object value, Collection<?> collection, String fieldName) {
            if (value != null && collection.contains(value)) {
                errors.add(fieldName + " must not be one of: " + collection);
            }
            return this;
        }
        
        /**
         * 自定义验证
         */
        public Validator custom(Object value, Predicate<Object> predicate, String fieldName, String message) {
            if (value != null && !predicate.test(value)) {
                errors.add(message != null ? message : fieldName + " is invalid");
            }
            return this;
        }
        
        /**
         * 验证集合不为空
         */
        public Validator notEmpty(Collection<?> collection, String fieldName) {
            if (collection == null || collection.isEmpty()) {
                errors.add(fieldName + " cannot be empty");
            }
            return this;
        }
        
        /**
         * 验证集合大小
         */
        public Validator size(Collection<?> collection, int min, int max, String fieldName) {
            if (collection != null) {
                int size = collection.size();
                if (size < min || size > max) {
                    errors.add(fieldName + " size must be between " + min + " and " + max);
                }
            }
            return this;
        }
        
        /**
         * 获取验证结果
         */
        public ValidationResult build() {
            return new ValidationResult(errors.isEmpty(), new ArrayList<>(errors));
        }
    }
    
    /**
     * 创建验证器
     * 
     * @return 验证器实例
     */
    public static Validator validator() {
        return new Validator();
    }
    
    /**
     * 验证邮箱格式
     * 
     * @param email 邮箱地址
     * @return 是否有效
     */
    public static boolean isValidEmail(String email) {
        return email != null && EMAIL_PATTERN.matcher(email).matches();
    }
    
    /**
     * 验证手机号格式
     * 
     * @param phone 手机号
     * @return 是否有效
     */
    public static boolean isValidPhone(String phone) {
        return phone != null && PHONE_PATTERN.matcher(phone).matches();
    }
    
    /**
     * 验证身份证号格式
     * 
     * @param idCard 身份证号
     * @return 是否有效
     */
    public static boolean isValidIdCard(String idCard) {
        return idCard != null && ID_CARD_PATTERN.matcher(idCard).matches();
    }
    
    /**
     * 验证URL格式
     * 
     * @param url URL地址
     * @return 是否有效
     */
    public static boolean isValidUrl(String url) {
        return url != null && URL_PATTERN.matcher(url).matches();
    }
    
    /**
     * 验证字符串是否为空
     * 
     * @param str 字符串
     * @return 是否为空
     */
    public static boolean isEmpty(String str) {
        return str == null || str.trim().isEmpty();
    }
    
    /**
     * 验证字符串是否不为空
     * 
     * @param str 字符串
     * @return 是否不为空
     */
    public static boolean isNotEmpty(String str) {
        return !isEmpty(str);
    }
    
    /**
     * 验证数字是否在指定范围内
     * 
     * @param value 数值
     * @param min 最小值
     * @param max 最大值
     * @return 是否在范围内
     */
    public static boolean isInRange(Number value, Number min, Number max) {
        if (value == null) return false;
        double val = value.doubleValue();
        return val >= min.doubleValue() && val <= max.doubleValue();
    }
    
    /**
     * 验证字符串长度是否在指定范围内
     * 
     * @param str 字符串
     * @param min 最小长度
     * @param max 最大长度
     * @return 是否在范围内
     */
    public static boolean isLengthInRange(String str, int min, int max) {
        if (str == null) return false;
        int length = str.length();
        return length >= min && length <= max;
    }
}