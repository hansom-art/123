# -*- coding: utf-8 -*-
"""极简 Markdown -> DOCX 生成器（不依赖第三方库）。

支持：# / ## / ### 标题、段落、- 列表、1. 列表、表格、``` 代码块、> 引用。
表格第一行为表头，第二行 --- 分隔行会被跳过。
用法：python md2docx.py input.md output.docx
"""
import re
import sys
import zipfile
from xml.sax.saxutils import escape

W = 'http://schemas.openxmlformats.org/wordprocessingml/2006/main'


def clean(text):
    text = text.replace('**', '').replace('`', '')
    return escape(text.strip())


def run(text, font='宋体', size=24, bold=False):
    rpr = f'<w:rPr><w:rFonts w:ascii="{font}" w:eastAsia="{font}" w:hAnsi="{font}"/>'
    if bold:
        rpr += '<w:b/>'
    rpr += f'<w:sz w:val="{size}"/><w:szCs w:val="{size}"/></w:rPr>'
    return f'<w:r>{rpr}<w:t xml:space="preserve">{clean(text)}</w:t></w:r>'


def para(text, kind='body'):
    if kind == 'h1':
        ppr = '<w:pPr><w:jc w:val="center"/><w:spacing before="0" after="240" line="280"/></w:pPr>'
        return f'<w:p>{ppr}{run(text, "黑体", 40, True)}</w:p>'
    if kind == 'h2':
        ppr = '<w:pPr><w:spacing before="280" after="120" line="300"/></w:pPr>'
        return f'<w:p>{ppr}{run(text, "黑体", 32, True)}</w:p>'
    if kind == 'h3':
        ppr = '<w:pPr><w:spacing before="180" after="80" line="300"/></w:pPr>'
        return f'<w:p>{ppr}{run(text, "黑体", 26, True)}</w:p>'
    if kind == 'bullet':
        ppr = ('<w:pPr><w:ind left="480" firstLine="0"/>'
               '<w:spacing before="0" after="40" line="340"/><w:jc w:val="both"/></w:pPr>')
        return f'<w:p>{ppr}{run("• " + text, "宋体", 24)}</w:p>'
    if kind == 'code':
        ppr = ('<w:pPr><w:ind left="480" firstLine="0"/>'
               '<w:spacing before="0" after="40" line="300"/></w:pPr>')
        return f'<w:p>{ppr}{run(text, "Consolas", 20)}</w:p>'
    if kind == 'quote':
        ppr = ('<w:pPr><w:ind left="360" firstLine="0"/>'
               '<w:spacing before="0" after="80" line="320"/><w:jc w:val="both"/></w:pPr>')
        return f'<w:p>{ppr}{run(text, "楷体", 22)}</w:p>'
    if kind == 'table':
        ppr = '<w:pPr><w:spacing before="0" after="0" line="260"/></w:pPr>'
        return f'<w:p>{ppr}{run(text, "宋体", 21)}</w:p>'
    ppr = ('<w:pPr><w:ind firstLine="480"/>'
           '<w:spacing before="0" after="80" line="360"/><w:jc w:val="both"/></w:pPr>')
    return f'<w:p>{ppr}{run(text, "宋体", 24)}</w:p>'


def cell(text, width, header=False):
    shade = '<w:shd w:val="clear" w:color="auto" w:fill="D9E2F3"/>' if header else ''
    tcpr = (f'<w:tcPr><w:tcW w:w="{width}" w:type="dxa"/>{shade}'
            '<w:vAlign w:val="center"/></w:tcPr>')
    return f'<w:tc>{tcpr}{para(text, "table" if not header else "table")}</w:tc>'


def table(rows):
    cols = max(len(r) for r in rows)
    width = int(9000 / cols)
    grid = ''.join(f'<w:gridCol w:w="{width}"/>' for _ in range(cols))
    borders = ('<w:tblBorders>'
               '<w:top w:val="single" w:sz="4" w:space="0" w:color="7F7F7F"/>'
               '<w:left w:val="single" w:sz="4" w:space="0" w:color="7F7F7F"/>'
               '<w:bottom w:val="single" w:sz="4" w:space="0" w:color="7F7F7F"/>'
               '<w:right w:val="single" w:sz="4" w:space="0" w:color="7F7F7F"/>'
               '<w:insideH w:val="single" w:sz="4" w:space="0" w:color="7F7F7F"/>'
               '<w:insideV w:val="single" w:sz="4" w:space="0" w:color="7F7F7F"/>'
               '</w:tblBorders>')
    tblpr = (f'<w:tblPr><w:tblW w:w="9000" w:type="dxa"/>{borders}'
             '<w:tblCellMar><w:top w:w="40" w:type="dxa"/><w:left w:w="80" w:type="dxa"/>'
             '<w:bottom w:w="40" w:type="dxa"/><w:right w:w="80" w:type="dxa"/></w:tblCellMar>'
             '</w:tblPr>')
    xml = [f'<w:tbl>{tblpr}<w:tblGrid>{grid}</w:tblGrid>']
    for i, row in enumerate(rows):
        cells = ''.join(cell(c, width, header=(i == 0)) for c in row)
        cells += ''.join(cell('', width) for _ in range(cols - len(row)))
        header = '<w:trPr><w:tblHeader/></w:trPr>' if i == 0 else ''
        xml.append(f'<w:tr>{header}{cells}</w:tr>')
    xml.append('</w:tbl>')
    return ''.join(xml)


def parse(md):
    lines = md.splitlines()
    out = []
    i = 0
    while i < len(lines):
        line = lines[i].rstrip()
        if not line.strip():
            i += 1
            continue
        if line.startswith('```'):
            i += 1
            while i < len(lines) and not lines[i].startswith('```'):
                out.append(para(lines[i], 'code'))
                i += 1
            i += 1
            continue
        if line.startswith('### '):
            out.append(para(line[4:], 'h3'))
        elif line.startswith('## '):
            out.append(para(line[3:], 'h2'))
        elif line.startswith('# '):
            out.append(para(line[2:], 'h1'))
        elif line.startswith('> '):
            out.append(para(line[2:], 'quote'))
        elif line.startswith('- '):
            out.append(para(line[2:], 'bullet'))
        elif re.match(r'^\d+\.\s', line):
            out.append(para(re.sub(r'^\d+\.\s', '', line), 'body'))
        elif line.strip().startswith('|'):
            rows = []
            while i < len(lines) and lines[i].strip().startswith('|'):
                raw = lines[i].strip().strip('|')
                if not re.match(r'^[\s:\-|]+$', raw):
                    rows.append([c.strip() for c in raw.split('|')])
                i += 1
            if rows:
                out.append(table(rows))
            continue
        elif line.strip() == '---':
            pass
        else:
            out.append(para(line, 'body'))
        i += 1
    return ''.join(out)


def build(md, path):
    body = parse(md)
    sect = ('<w:sectPr><w:pgSz w:w="11906" w:h="16838"/>'
            '<w:pgMar w:top="1440" w:right="1800" w:bottom="1440" w:left="1800" '
            'w:header="851" w:footer="992" w:gutter="0"/></w:sectPr>')
    document = (f'<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
                f'<w:document xmlns:w="{W}"><w:body>{body}{sect}</w:body></w:document>')
    content_types = ('<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
                     '<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">'
                     '<Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>'
                     '<Default Extension="xml" ContentType="application/xml"/>'
                     '<Override PartName="/word/document.xml" '
                     'ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/>'
                     '<Override PartName="/word/styles.xml" '
                     'ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.styles+xml"/>'
                     '</Types>')
    rels = ('<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
            '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">'
            '<Relationship Id="rId1" '
            'Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" '
            'Target="word/document.xml"/></Relationships>')
    doc_rels = ('<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
                '<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">'
                '<Relationship Id="rId1" '
                'Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/styles" '
                'Target="styles.xml"/></Relationships>')
    styles = ('<?xml version="1.0" encoding="UTF-8" standalone="yes"?>'
              f'<w:styles xmlns:w="{W}"><w:docDefaults><w:rPrDefault><w:rPr>'
              '<w:rFonts w:ascii="宋体" w:eastAsia="宋体" w:hAnsi="宋体"/>'
              '<w:sz w:val="24"/><w:szCs w:val="24"/></w:rPr></w:rPrDefault>'
              '<w:pPrDefault><w:pPr><w:spacing line="360"/></w:pPr></w:pPrDefault>'
              '</w:docDefaults></w:styles>')
    with zipfile.ZipFile(path, 'w', zipfile.ZIP_DEFLATED) as z:
        z.writestr('[Content_Types].xml', content_types)
        z.writestr('_rels/.rels', rels)
        z.writestr('word/document.xml', document)
        z.writestr('word/_rels/document.xml.rels', doc_rels)
        z.writestr('word/styles.xml', styles)


def main():
    if len(sys.argv) != 3:
        print('usage: python md2docx.py input.md output.docx')
        return
    with open(sys.argv[1], 'r', encoding='utf-8') as f:
        md = f.read()
    build(md, sys.argv[2])
    print('written:', sys.argv[2])


if __name__ == '__main__':
    main()
