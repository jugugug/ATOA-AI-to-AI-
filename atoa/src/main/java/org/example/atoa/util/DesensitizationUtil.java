// 脱敏工具类：对姓名、手机号、邮箱、身份证号等敏感信息进行脱敏处理，保护用户隐私
package org.example.atoa.util;

// 导入正则匹配器，用于在字符串中查找和替换匹配的模式
import java.util.regex.Matcher;
// 导入正则编译模式，用于预编译正则表达式提高匹配性能
import java.util.regex.Pattern;

// 脱敏工具类，所有方法为静态方法，无需实例化即可调用
public class DesensitizationUtil {

    // 手机号脱敏正则：匹配中国大陆手机号，捕获前3位和后4位，中间4位替换为****
    private static final Pattern PHONE_PATTERN = Pattern.compile("(1[3-9]\\d)\\d{4}(\\d{4})");
    // 邮箱脱敏正则：捕获前2个字符和@及域名部分，中间字符替换为***
    private static final Pattern EMAIL_PATTERN = Pattern.compile("(\\w{2})\\w+(@\\w+\\.\\w+)");
    // 中文姓名脱敏正则：捕获第1个中文字符和剩余中文字符，剩余部分替换为等量*
    private static final Pattern NAME_PATTERN = Pattern.compile("([\\u4e00-\\u9fa5]{1})([\\u4e00-\\u9fa5]+)");
    // 身份证号脱敏正则：捕获前4位和后4位，中间10位替换为**********
    private static final Pattern ID_CARD_PATTERN = Pattern.compile("(\\d{4})\\d{10}(\\d{4})");

    // 手机号脱敏方法：将中间4位替换为****
    public static String desensitizePhone(String phone) {
        // 空值或空白字符串直接返回，不做处理
        if (phone == null || phone.isBlank()) return phone;
        // 使用正则匹配手机号
        Matcher m = PHONE_PATTERN.matcher(phone);
        // 如果匹配成功，保留前3位和后4位，中间用****替代
        if (m.find()) {
            // 拼接：第1组（前3位）+ "****" + 第2组（后4位）
            return m.group(1) + "****" + m.group(2);
        }
        // 非标准手机号格式但长度>=7时，保留前3位和后4位
        if (phone.length() >= 7) {
            // 截取前3位 + "****" + 截取后4位
            return phone.substring(0, 3) + "****" + phone.substring(phone.length() - 4);
        }
        // 长度不足7位的短号码，全部用***替代
        return "***";
    }

    // 邮箱脱敏方法：将@前的中间部分替换为***
    public static String desensitizeEmail(String email) {
        // 空值或空白字符串直接返回
        if (email == null || email.isBlank()) return email;
        // 使用正则匹配邮箱
        Matcher m = EMAIL_PATTERN.matcher(email);
        // 如果匹配成功，保留前2个字符和@及域名，中间用***替代
        if (m.find()) {
            // 拼接：第1组（前2字符）+ "***" + 第2组（@及域名）
            return m.group(1) + "***" + m.group(2);
        }
        // 正则未匹配时，尝试按@分割手动处理
        if (email.contains("@")) {
            // 按@分割邮箱为用户名部分和域名部分
            String[] parts = email.split("@");
            // 用户名部分长度>2时，保留前2个字符
            if (parts[0].length() > 2) {
                // 保留前2字符 + "***" + @ + 域名
                return parts[0].substring(0, 2) + "***@" + parts[1];
            }
        }
        // 无法识别的邮箱格式，返回通用脱敏结果
        return "***@***";
    }

    // 中文姓名脱敏方法：保留姓氏，名字用等量*替代
    public static String desensitizeName(String name) {
        // 空值或空白字符串直接返回
        if (name == null || name.isBlank()) return name;
        // 使用正则匹配中文名字
        Matcher m = NAME_PATTERN.matcher(name);
        // 如果匹配成功，保留第1个中文字（姓氏），其余用等量*替代
        if (m.find()) {
            // 拼接：第1组（姓氏）+ 与第2组（名字）等长度的*号
            return m.group(1) + "*" .repeat(m.group(2).length());
        }
        // 非中文名字但长度>=2时，保留首字符
        if (name.length() >= 2) {
            // 保留首字符 + 其余用*替代
            return name.charAt(0) + "*".repeat(name.length() - 1);
        }
        // 单字符名字，直接用*替代
        return "*";
    }

    // 身份证号脱敏方法：保留前4位和后4位，中间10位用**********替代
    public static String desensitizeIdCard(String idCard) {
        // 空值或空白字符串直接返回
        if (idCard == null || idCard.isBlank()) return idCard;
        // 使用正则匹配18位身份证号
        Matcher m = ID_CARD_PATTERN.matcher(idCard);
        // 如果匹配成功，保留前4位和后4位
        if (m.find()) {
            // 拼接：第1组（前4位）+ 10个* + 第2组（后4位）
            return m.group(1) + "**********" + m.group(2);
        }
        // 非标准身份证号但长度>=8时，保留前4位和后4位
        if (idCard.length() >= 8) {
            // 截取前4位 + "****" + 截取后4位
            return idCard.substring(0, 4) + "****" + idCard.substring(idCard.length() - 4);
        }
        // 长度不足8位，全部用****替代
        return "****";
    }

    // 通用文本脱敏方法：使用自定义正则模式将匹配的敏感内容替换为***
    public static String desensitizeText(String text, Pattern sensitivePattern) {
        // 空值或空白字符串直接返回
        if (text == null || text.isBlank()) return text;
        // 使用传入的正则模式将所有匹配的内容替换为***
        return sensitivePattern.matcher(text).replaceAll("***");
    }
}
