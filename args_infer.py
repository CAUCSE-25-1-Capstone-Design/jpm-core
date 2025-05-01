import sys
import nltk
from transformers import AutoTokenizer, AutoModelForSeq2SeqLM

# nltk.download('punkt')  # 최초 1회만 실행
# nltk.download('punkt_tab')  # 최초 1회만 실행
model_name = "C:\\Users\\PC\\Desktop\\Java\\IntelliJ_ws\\jpm-core\\dz"
tokenizer = AutoTokenizer.from_pretrained(model_name)
model = AutoModelForSeq2SeqLM.from_pretrained(model_name)

def predict(text):
    max_input_length = 128
    inputs = ["Command: " + text]
    inputs = tokenizer(inputs, max_length=max_input_length, truncation=True, return_tensors="pt")
    output = model.generate(**inputs, num_beams=8, do_sample=True, min_length=10, max_length=64)
    decoded_output = tokenizer.batch_decode(output, skip_special_tokens=True)[0]
    return nltk.sent_tokenize(decoded_output.strip())[0]

if __name__ == "__main__":
    if len(sys.argv) < 2:
        print("No input provided")
        sys.exit(1)

    text = sys.argv[1]
    result = predict(text)
    print(result)
