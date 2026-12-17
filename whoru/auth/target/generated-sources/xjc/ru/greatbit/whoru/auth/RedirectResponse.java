package ru.greatbit.whoru.auth;

import java.io.Serializable;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import jakarta.xml.bind.annotation.XmlElement;
import jakarta.xml.bind.annotation.XmlType;
import org.jvnet.jaxb.lang.CopyStrategy;
import org.jvnet.jaxb.lang.CopyTo;
import org.jvnet.jaxb.lang.Equals;
import org.jvnet.jaxb.lang.EqualsStrategy;
import org.jvnet.jaxb.lang.HashCode;
import org.jvnet.jaxb.lang.HashCodeStrategy;
import org.jvnet.jaxb.lang.JAXBCopyStrategy;
import org.jvnet.jaxb.lang.JAXBEqualsStrategy;
import org.jvnet.jaxb.lang.JAXBHashCodeStrategy;
import org.jvnet.jaxb.lang.JAXBMergeStrategy;
import org.jvnet.jaxb.lang.JAXBToStringStrategy;
import org.jvnet.jaxb.lang.MergeFrom;
import org.jvnet.jaxb.lang.MergeStrategy;
import org.jvnet.jaxb.lang.ToString;
import org.jvnet.jaxb.lang.ToStringStrategy;
import org.jvnet.jaxb.locator.ObjectLocator;
import org.jvnet.jaxb.locator.util.LocatorUtils;


/**
 * <p>Java class for RedirectResponse complex type</p>.
 * 
 * <p>The following schema fragment specifies the expected content contained within this class.</p>
 * 
 * <pre>{@code
 * <complexType name="RedirectResponse">
 *   <complexContent>
 *     <restriction base="{http://www.w3.org/2001/XMLSchema}anyType">
 *       <sequence>
 *         <element name="url" type="{http://www.w3.org/2001/XMLSchema}string"/>
 *         <element name="retpathParamName" type="{http://www.w3.org/2001/XMLSchema}string"/>
 *         <element name="strictUrl" type="{http://www.w3.org/2001/XMLSchema}boolean"/>
 *       </sequence>
 *     </restriction>
 *   </complexContent>
 * </complexType>
 * }</pre>
 * 
 * 
 */
@XmlAccessorType(XmlAccessType.FIELD)
@XmlType(name = "RedirectResponse", propOrder = {
    "url",
    "retpathParamName",
    "strictUrl"
})
public class RedirectResponse implements Serializable, Cloneable, CopyTo, Equals, HashCode, MergeFrom, ToString
{

    private static final long serialVersionUID = 1L;
    @XmlElement(required = true)
    protected String url;
    @XmlElement(required = true)
    protected String retpathParamName;
    protected boolean strictUrl;

    /**
     * Default no-arg constructor
     * 
     */
    public RedirectResponse() {
        super();
    }

    /**
     * Fully-initialising value constructor
     * 
     */
    public RedirectResponse(final String url, final String retpathParamName, final boolean strictUrl) {
        this.url = url;
        this.retpathParamName = retpathParamName;
        this.strictUrl = strictUrl;
    }

    /**
     * Gets the value of the url property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getUrl() {
        return url;
    }

    /**
     * Sets the value of the url property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setUrl(String value) {
        this.url = value;
    }

    /**
     * Gets the value of the retpathParamName property.
     * 
     * @return
     *     possible object is
     *     {@link String }
     *     
     */
    public String getRetpathParamName() {
        return retpathParamName;
    }

    /**
     * Sets the value of the retpathParamName property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     *     
     */
    public void setRetpathParamName(String value) {
        this.retpathParamName = value;
    }

    /**
     * Gets the value of the strictUrl property.
     * 
     */
    public boolean isStrictUrl() {
        return strictUrl;
    }

    /**
     * Sets the value of the strictUrl property.
     * 
     */
    public void setStrictUrl(boolean value) {
        this.strictUrl = value;
    }

    @Override
    public Object clone() {
        return copyTo(createNewInstance());
    }

    @Override
    public Object copyTo(Object target) {
        final CopyStrategy strategy = JAXBCopyStrategy.getInstance();
        return copyTo(null, target, strategy);
    }

    @Override
    public Object copyTo(ObjectLocator locator, Object target, CopyStrategy strategy) {
        final Object draftCopy = ((target == null)?createNewInstance():target);
        if (draftCopy instanceof RedirectResponse) {
            final RedirectResponse copy = ((RedirectResponse) draftCopy);
            {
                Boolean urlShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, (this.url!= null));
                if (urlShouldBeCopiedAndSet == Boolean.TRUE) {
                    String sourceUrl;
                    sourceUrl = this.getUrl();
                    String copyUrl = ((String) strategy.copy(LocatorUtils.property(locator, "url", sourceUrl), sourceUrl, (this.url!= null)));
                    copy.setUrl(copyUrl);
                } else {
                    if (urlShouldBeCopiedAndSet == Boolean.FALSE) {
                        copy.url = null;
                    }
                }
            }
            {
                Boolean retpathParamNameShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, (this.retpathParamName!= null));
                if (retpathParamNameShouldBeCopiedAndSet == Boolean.TRUE) {
                    String sourceRetpathParamName;
                    sourceRetpathParamName = this.getRetpathParamName();
                    String copyRetpathParamName = ((String) strategy.copy(LocatorUtils.property(locator, "retpathParamName", sourceRetpathParamName), sourceRetpathParamName, (this.retpathParamName!= null)));
                    copy.setRetpathParamName(copyRetpathParamName);
                } else {
                    if (retpathParamNameShouldBeCopiedAndSet == Boolean.FALSE) {
                        copy.retpathParamName = null;
                    }
                }
            }
            {
                Boolean strictUrlShouldBeCopiedAndSet = strategy.shouldBeCopiedAndSet(locator, true);
                if (strictUrlShouldBeCopiedAndSet == Boolean.TRUE) {
                    boolean sourceStrictUrl;
                    sourceStrictUrl = this.isStrictUrl();
                    boolean copyStrictUrl = strategy.copy(LocatorUtils.property(locator, "strictUrl", sourceStrictUrl), sourceStrictUrl, true);
                    copy.setStrictUrl(copyStrictUrl);
                } else {
                    if (strictUrlShouldBeCopiedAndSet == Boolean.FALSE) {
                    }
                }
            }
        }
        return draftCopy;
    }

    @Override
    public Object createNewInstance() {
        return new RedirectResponse();
    }

    @Override
    public boolean equals(ObjectLocator thisLocator, ObjectLocator thatLocator, Object object, EqualsStrategy strategy) {
        if ((object == null)||(this.getClass()!= object.getClass())) {
            return false;
        }
        if (this == object) {
            return true;
        }
        final RedirectResponse that = ((RedirectResponse) object);
        {
            String lhsUrl;
            lhsUrl = this.getUrl();
            String rhsUrl;
            rhsUrl = that.getUrl();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "url", lhsUrl), LocatorUtils.property(thatLocator, "url", rhsUrl), lhsUrl, rhsUrl, (this.url!= null), (that.url!= null))) {
                return false;
            }
        }
        {
            String lhsRetpathParamName;
            lhsRetpathParamName = this.getRetpathParamName();
            String rhsRetpathParamName;
            rhsRetpathParamName = that.getRetpathParamName();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "retpathParamName", lhsRetpathParamName), LocatorUtils.property(thatLocator, "retpathParamName", rhsRetpathParamName), lhsRetpathParamName, rhsRetpathParamName, (this.retpathParamName!= null), (that.retpathParamName!= null))) {
                return false;
            }
        }
        {
            boolean lhsStrictUrl;
            lhsStrictUrl = this.isStrictUrl();
            boolean rhsStrictUrl;
            rhsStrictUrl = that.isStrictUrl();
            if (!strategy.equals(LocatorUtils.property(thisLocator, "strictUrl", lhsStrictUrl), LocatorUtils.property(thatLocator, "strictUrl", rhsStrictUrl), lhsStrictUrl, rhsStrictUrl, true, true)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean equals(Object object) {
        final EqualsStrategy strategy = JAXBEqualsStrategy.getInstance();
        return equals(null, null, object, strategy);
    }

    @Override
    public String toString() {
        final ToStringStrategy strategy = JAXBToStringStrategy.getInstance();
        final StringBuilder buffer = new StringBuilder();
        append(null, buffer, strategy);
        return buffer.toString();
    }

    @Override
    public StringBuilder append(ObjectLocator locator, StringBuilder buffer, ToStringStrategy strategy) {
        strategy.appendStart(locator, this, buffer);
        appendFields(locator, buffer, strategy);
        strategy.appendEnd(locator, this, buffer);
        return buffer;
    }

    @Override
    public StringBuilder appendFields(ObjectLocator locator, StringBuilder buffer, ToStringStrategy strategy) {
        {
            String theUrl;
            theUrl = this.getUrl();
            strategy.appendField(locator, this, "url", buffer, theUrl, (this.url!= null));
        }
        {
            String theRetpathParamName;
            theRetpathParamName = this.getRetpathParamName();
            strategy.appendField(locator, this, "retpathParamName", buffer, theRetpathParamName, (this.retpathParamName!= null));
        }
        {
            boolean theStrictUrl;
            theStrictUrl = this.isStrictUrl();
            strategy.appendField(locator, this, "strictUrl", buffer, theStrictUrl, true);
        }
        return buffer;
    }

    @Override
    public int hashCode(ObjectLocator locator, HashCodeStrategy strategy) {
        int currentHashCode = 1;
        {
            String theUrl;
            theUrl = this.getUrl();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "url", theUrl), currentHashCode, theUrl, (this.url!= null));
        }
        {
            String theRetpathParamName;
            theRetpathParamName = this.getRetpathParamName();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "retpathParamName", theRetpathParamName), currentHashCode, theRetpathParamName, (this.retpathParamName!= null));
        }
        {
            boolean theStrictUrl;
            theStrictUrl = this.isStrictUrl();
            currentHashCode = strategy.hashCode(LocatorUtils.property(locator, "strictUrl", theStrictUrl), currentHashCode, theStrictUrl, true);
        }
        return currentHashCode;
    }

    @Override
    public int hashCode() {
        final HashCodeStrategy strategy = JAXBHashCodeStrategy.getInstance();
        return this.hashCode(null, strategy);
    }

    @Override
    public void mergeFrom(Object left, Object right) {
        final MergeStrategy strategy = JAXBMergeStrategy.getInstance();
        mergeFrom(null, null, left, right, strategy);
    }

    @Override
    public void mergeFrom(ObjectLocator leftLocator, ObjectLocator rightLocator, Object left, Object right, MergeStrategy strategy) {
        if (right instanceof RedirectResponse) {
            final RedirectResponse target = this;
            final RedirectResponse leftObject = ((RedirectResponse) left);
            final RedirectResponse rightObject = ((RedirectResponse) right);
            {
                Boolean urlShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, (leftObject.url!= null), (rightObject.url!= null));
                if (urlShouldBeMergedAndSet == Boolean.TRUE) {
                    String lhsUrl;
                    lhsUrl = leftObject.getUrl();
                    String rhsUrl;
                    rhsUrl = rightObject.getUrl();
                    String mergedUrl = ((String) strategy.merge(LocatorUtils.property(leftLocator, "url", lhsUrl), LocatorUtils.property(rightLocator, "url", rhsUrl), lhsUrl, rhsUrl, (leftObject.url!= null), (rightObject.url!= null)));
                    target.setUrl(mergedUrl);
                } else {
                    if (urlShouldBeMergedAndSet == Boolean.FALSE) {
                        target.url = null;
                    }
                }
            }
            {
                Boolean retpathParamNameShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, (leftObject.retpathParamName!= null), (rightObject.retpathParamName!= null));
                if (retpathParamNameShouldBeMergedAndSet == Boolean.TRUE) {
                    String lhsRetpathParamName;
                    lhsRetpathParamName = leftObject.getRetpathParamName();
                    String rhsRetpathParamName;
                    rhsRetpathParamName = rightObject.getRetpathParamName();
                    String mergedRetpathParamName = ((String) strategy.merge(LocatorUtils.property(leftLocator, "retpathParamName", lhsRetpathParamName), LocatorUtils.property(rightLocator, "retpathParamName", rhsRetpathParamName), lhsRetpathParamName, rhsRetpathParamName, (leftObject.retpathParamName!= null), (rightObject.retpathParamName!= null)));
                    target.setRetpathParamName(mergedRetpathParamName);
                } else {
                    if (retpathParamNameShouldBeMergedAndSet == Boolean.FALSE) {
                        target.retpathParamName = null;
                    }
                }
            }
            {
                Boolean strictUrlShouldBeMergedAndSet = strategy.shouldBeMergedAndSet(leftLocator, rightLocator, true, true);
                if (strictUrlShouldBeMergedAndSet == Boolean.TRUE) {
                    boolean lhsStrictUrl;
                    lhsStrictUrl = leftObject.isStrictUrl();
                    boolean rhsStrictUrl;
                    rhsStrictUrl = rightObject.isStrictUrl();
                    boolean mergedStrictUrl = ((boolean) strategy.merge(LocatorUtils.property(leftLocator, "strictUrl", lhsStrictUrl), LocatorUtils.property(rightLocator, "strictUrl", rhsStrictUrl), lhsStrictUrl, rhsStrictUrl, true, true));
                    target.setStrictUrl(mergedStrictUrl);
                } else {
                    if (strictUrlShouldBeMergedAndSet == Boolean.FALSE) {
                    }
                }
            }
        }
    }

    /**
     * Sets the value of the url property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     * @return
     *     The class instance
     */
    public RedirectResponse withUrl(String value) {
        setUrl(value);
        return this;
    }

    /**
     * Sets the value of the retpathParamName property.
     * 
     * @param value
     *     allowed object is
     *     {@link String }
     * @return
     *     The class instance
     */
    public RedirectResponse withRetpathParamName(String value) {
        setRetpathParamName(value);
        return this;
    }

    /**
     * Sets the value of the strictUrl property.
     * 
     * @param value
     *     allowed object is
     *     boolean
     * @return
     *     The class instance
     */
    public RedirectResponse withStrictUrl(boolean value) {
        setStrictUrl(value);
        return this;
    }

}
