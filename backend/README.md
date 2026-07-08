# ReadApp Backend

Spring Boot 后端工程，负责文档上传、解析和转换。当前支持输入 `.doc`、`.docx`、`.txt`，输出 `EPUB`、`TXT`、`HTML`，其中 EPUB 会生成符合 EPUB 3 基础结构的 `application/epub+zip` 文件包。

运行要求：JDK 17+、Maven 3.9+。

## 启动

```bash
cd backend
mvn spring-boot:run
```

默认端口：`8090`

## API

```http
GET /api/v1/health
GET /api/v1/documents/formats
POST /api/v1/documents/parse
GET /api/v1/conversions/formats
POST /api/v1/conversions
```

`POST /api/v1/documents/parse` 使用 `multipart/form-data`：

```text
file: 待解析文件
```

`POST /api/v1/conversions` 使用 `multipart/form-data`：

```text
file: 待转换文件
targetFormat: EPUB | TXT | HTML
options: 可选 JSON，结构见 ConversionOptions
```

## 扩展新输入格式

新增输入格式时，只需要实现 `DocumentParser` 并标记为 Spring Bean：

```java
@Component
public class MarkdownDocumentParser implements DocumentParser {
    @Override
    public Set<SupportedFormat> supportedFormats() {
        return Set.of(new SupportedFormat("md", "Markdown", "text"));
    }

    @Override
    public ParsedDocument parse(MultipartFile file) {
        // 解析逻辑
    }
}
```

`DocumentParserRegistry` 会自动发现该 Bean，无需改 controller。

## 扩展新输出格式

新增输出格式时：

1. 在 `TargetFormat` 中增加枚举值。
2. 实现 `DocumentWriter` 并标记为 Spring Bean。
3. 在 writer 中接入真实生成逻辑。

这种结构把“输入解析”和“输出生成”分开，后续可以独立扩展 Markdown、EPUB、MOBI 等格式。
