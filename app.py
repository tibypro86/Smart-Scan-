import streamlit as st
import google.generativeai as genai
from PIL import Image

# 1. Page Configuration
st.set_page_config(page_title="Gemini Smart-Scan", page_icon="🛡️")

st.title("🛡️ Smart-Scan Expense Auditor (Gemini Edition)")
st.markdown("### Powered by Google Gemini Free Tier")

# 2. Sidebar for API Key
with st.sidebar:
    st.header("Settings")
    api_key = st.text_input("Enter Gemini API Key", type="password")
    st.info("Get a free key at aistudio.google.com")

# 3. File Uploader
uploaded_file = st.file_uploader("Upload a receipt (Image)", type=["jpg", "png", "jpeg"])

if uploaded_file:
    # Open the image for the AI
    img = Image.open(uploaded_file)
    st.image(img, caption="Uploaded Receipt", use_container_width=True)
    
    if st.button("🚀 Audit Receipt"):
        if not api_key:
            st.error("Please enter your Gemini API Key in the sidebar!")
        else:
            try:
                # Configure Gemini
                genai.configure(api_key=api_key)
                model = genai.GenerativeModel('gemini-2.5-flash-lite')
                
                with st.spinner("Gemini is analyzing for tax deductions..."):
                    # The "AI Twist": Prompting for extraction + justification
                    prompt = """
                    You are a professional Tax Auditor. Look at this receipt image and:
                    1. Extract Merchant Name, Total Amount, and Date.
                    2. Assign a standard Tax Category (e.g. Meals, Office Supplies, Travel).
                    3. Provide a brief justification on why this is or isn't tax deductible.
                    Return the results in a clean, readable format.
                    """
                    
                    # Generate content (sending both text prompt and image)
                    response = model.generate_content([prompt, img])
                    
                    # 4. Display Results
                    st.success("Analysis Complete!")
                    st.markdown("---")
                    st.subheader("Audit Results")
                    st.write(response.text)
                    
            except Exception as e:
                st.error(f"Error: {e}")

# 5. Dashboard View
st.sidebar.markdown("---")
st.sidebar.metric("Status", "Ready to Scan")