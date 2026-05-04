import re

def extract_invoice_data(text):
    data = {"date": "N/A", "total_amount": "N/A", "invoice_number": "N/A"}
    
    # 1. Date
    date_match = re.search(r'\b(\d{1,2}[\/\-\.]\d{1,2}[\/\-\.]\d{2,4}|(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*[\s\.\,]*\d{1,2}[\s\.\,]*\d{4}|\d{1,2}[\s\.\,]*(?:Jan|Feb|Mar|Apr|May|Jun|Jul|Aug|Sep|Oct|Nov|Dec)[a-z]*[\s\.\,]*\d{4})\b', text, re.IGNORECASE)
    if date_match:
        data["date"] = date_match.group(1)
        
    # 2. Amount
    # Matches "Total Amount: INR 47,925.00", "Total: 38,991.00", "Total amounts (INR) 38,991.00"
    amt_match = re.search(r'(?:Total|Amount|INR)[\sA-Za-z\(\):]*?(\d{1,3}(?:[\,\.]\d{2,3})*[\.\,]\d{2})', text, re.IGNORECASE)
    if amt_match:
        data["total_amount"] = amt_match.group(1)
        
    # 3. Invoice Number
    inv_match = re.search(r'(?:Invoice No|Invoice Number|Inv\.? No|Bill No|Bill)[\s\.:]*?([A-Za-z0-9\-\/]+)', text, re.IGNORECASE)
    if inv_match:
        if len(inv_match.group(1)) > 3 and inv_match.group(1).upper() != 'DATE':
            data["invoice_number"] = inv_match.group(1)
            
    return data

t1 = "Invoice Number: 17-18/JH/97\nInvoice Date: July 26, 2017\nInvoice Amount: INR 47,925.00\nTotal Amounts (INR) 38,991.00"
t2 = "Bill No : 404404011-001649\nBill Dt : 17/04/2026\nTotal 244.77"

print("T1:", extract_invoice_data(t1))
print("T2:", extract_invoice_data(t2))
