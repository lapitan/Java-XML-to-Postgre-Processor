package org.softmotion.xml.parser

import groovy.xml.XmlSlurper
import groovy.xml.slurpersupport.GPathResult
import javax.xml.parsers.SAXParserFactory

class XmlParserService {

    private GPathResult root

    XmlParserService(String url) {
        def factory = SAXParserFactory.newInstance()

        factory.setValidating(false)

        factory.setFeature("http://xml.org/sax/features/validation", false)
        factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false)
        factory.setFeature("http://xml.org/sax/features/external-general-entities", false)
        factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false)

        def slurper = new XmlSlurper(factory.newSAXParser())

        this.root = slurper.parse(url)
    }

    List<String> getTableNames() {
        return root.shop.children()
                .findAll { it.children().size() > 0 }
                .collect { it.name() }
    }

    List<String> getColumnNames(String tableName) {
        def columns = [] as Set

        def items = root.shop."$tableName".children()

        items.each { item ->
            item.attributes().keySet().each { columns.add(it.toString()) }
            item.children().each { columns.add(it.name()) }
        }

        return columns.toList()
    }

    List<Map<String, String>> getTableData(String tableName) {
        def resultList = []
        def items = root.shop."$tableName".children()

        items.each { item ->
            def row = [:]

            item.attributes().each { k, v ->
                row[k.toString()] = v.toString()
            }

            item.children().each { child ->
                row[child.name()] = child.text()
            }

            resultList.add(row)
        }

        return resultList
    }
}
